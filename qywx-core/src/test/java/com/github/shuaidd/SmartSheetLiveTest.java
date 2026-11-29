package com.github.shuaidd;

import com.github.shuaidd.client.config.ApplicationProperties;
import com.github.shuaidd.config.QywxConfig;
import com.github.shuaidd.dto.smartsheet.*;
import com.github.shuaidd.dto.wedoc.DocBaseInfo;
import com.github.shuaidd.exception.ParamCheckException;
import com.github.shuaidd.exception.WeChatException;
import com.github.shuaidd.resquest.smartsheet.*;
import com.github.shuaidd.resquest.wedoc.CreateDocRequest;
import com.github.shuaidd.resquest.wedoc.DocIdFormIdRequest;
import com.github.shuaidd.response.smartsheet.*;
import com.github.shuaidd.response.wedoc.CreateDocResponse;
import com.github.shuaidd.response.wedoc.GetDocBaseResponse;
import com.github.shuaidd.service.DocumentService;
import com.github.shuaidd.service.SmartSheetService;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.MethodOrderer;
import org.junit.jupiter.api.Order;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestInstance;
import org.junit.jupiter.api.TestMethodOrder;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.api.extension.ExtensionContext;
import org.junit.jupiter.api.extension.TestExecutionExceptionHandler;
import org.junit.jupiter.api.function.Executable;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

import static org.junit.jupiter.api.Assertions.*;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

/**
 * 智能表格接口的真实企业微信联调：用自建应用的 corpId + secret 把 qywx-core 的 {@code SmartSheetService} 27 个公开方法
 * 从创建智能表格、子表、字段、视图、记录、编组到权限规则完整跑一遍。
 * <p>
 * 默认跳过；只有显式设置 {@code QYWX_LIVE=true} 时才执行，避免普通构建依赖网络与凭据。读取环境变量：
 * {@code QYWX_CORP_ID}（企业号）、{@code QYWX_SECRET}（自建应用 secret）、{@code QYWX_APP}（应用名，默认 smartsheet-live）、
 * {@code QYWX_AGENT_ID}（应用 agentId，默认 1000002；只写进配置，qywx-core 不会把它带进请求）。
 * <p>
 * 覆盖范围按调用顺序组织：
 * <ul>
 * <li>10-16：create_doc(doc_type=10) -&gt; get_doc_base_info -&gt; get_sheet -&gt; add_sheet -&gt; update_sheet -&gt; delete_sheet；</li>
 * <li>20-24：add_fields（19 种字段类型逐个新建 + URL 类型）-&gt; get_fields（全量 / 分页 / field_ids / field_titles）
 * -&gt; update_fields -&gt; delete_fields；</li>
 * <li>30-34：add_view（GRID / KANBAN / GALLERY / GANTT / CALENDAR）-&gt; update_view -&gt; get_views -&gt; delete_views；</li>
 * <li>40-44：add_records -&gt; get_records（record_ids / FIELD_ID / FIELD_TITLE / sort）-&gt; update_records -&gt; delete_records；</li>
 * <li>50-54：add_field_group -&gt; update_field_group -&gt; get_field_groups -&gt; delete_field_groups，以及 Service 层参数校验；</li>
 * <li>60-62：get_sheet_priv -&gt; update_sheet_priv -&gt; create_rule -&gt; mod_rule_member -&gt; delete_rule；</li>
 * <li>70：get_automation_group_chat_list。</li>
 * </ul>
 * <p>
 * 数据清理：本次新建的智能表格在 {@code @AfterAll} 里整篇删除（子表 / 字段 / 记录随之消失）；设置
 * {@code QYWX_SMART_SHEET_KEEP=true} 时保留文档，docid 写入 {@code %TEMP%\qywx-smartsheet-docid.txt} 供后续使用。
 * 所有输出只打印数量、长度与错误码，不打印 secret、access_token、docid、字段 id、记录 id 与成员信息。
 * <p>
 * 自建应用未开通对应权限时企业微信返回 48002 / 48004：按「跳过」处理并打出错误码（这是企业微信的授权策略，不是 SDK 缺陷）；
 * 其余异常照常让用例失败。
 * <p>
 * 运行（仓库根目录，PowerShell）：
 * <pre>
 * $env:QYWX_LIVE='true'; $env:QYWX_CORP_ID='企业号'; $env:QYWX_SECRET='自建应用secret'
 * mvn -B -pl qywx-core -am test "-Dtest=SmartSheetLiveTest" "-Dsurefire.failIfNoSpecifiedTests=false"
 * </pre>
 *
 * @author ddshuai
 * date 2026-11-29
 **/
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
@EnabledIfEnvironmentVariable(named = "QYWX_LIVE", matches = "true")
@ExtendWith(SmartSheetLiveTest.PermissionDeniedHandler.class)
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
public class SmartSheetLiveTest {

    private static final String DEFAULT_APP = "smartsheet-live";

    private static final String DEFAULT_AGENT_ID = "1000002";

    /** 凭据权限范围不足的错误码：48002 api forbidden、48004 授权关系无效 */
    private static final List<String> PERMISSION_DENIED = Arrays.asList("48002", "48004");

    /** 智能表格在 create_doc 里的 doc_type */
    private static final int DOC_TYPE_SMART_SHEET = 10;

    /** 普通文档的 doc_type：createSmartSheet 必须无视调用方传入的这个值 */
    private static final int DOC_TYPE_DOCUMENT = 3;

    /** 非法的 docid：不可能是真实文档，用来探 IP 白名单 */
    private static final String BOGUS_DOC_ID = "invalid-doc-id-for-live-test";

    private static final String STAMP = String.valueOf(System.currentTimeMillis());

    private static final String MARKER = "qywx-core-smartsheet-live-" + STAMP;

    /** 新建智能表格默认自带的可见子表类型 */
    private static final String SHEET_TYPE_SMART_SHEET = "smartsheet";

    /** 记录值的 key_type：按字段标题 / 按字段 id */
    private static final String KEY_TYPE_FIELD_TITLE = "CELL_VALUE_KEY_TYPE_FIELD_TITLE";

    private static final String KEY_TYPE_FIELD_ID = "CELL_VALUE_KEY_TYPE_FIELD_ID";

    /** 企业微信默认日期字段的 format 原样回传 */
    private static final String DEFAULT_DATE_TIME_FORMAT = "yyyy\"年\"m\"月\"d\"日\"";

    private static final int PAGE_LIMIT = 100;

    private static final String ENV_KEEP = "QYWX_SMART_SHEET_KEEP";

    private static final String FIELD_TYPE_TEXT = "FIELD_TYPE_TEXT";

    private static final String FIELD_TYPE_NUMBER = "FIELD_TYPE_NUMBER";

    private static final String FIELD_TYPE_CHECKBOX = "FIELD_TYPE_CHECKBOX";

    private static final String FIELD_TYPE_SINGLE_SELECT = "FIELD_TYPE_SINGLE_SELECT";

    private static final String FIELD_TYPE_SELECT = "FIELD_TYPE_SELECT";

    private static final String FIELD_TYPE_PROGRESS = "FIELD_TYPE_PROGRESS";

    private static final String FIELD_TYPE_PERCENTAGE = "FIELD_TYPE_PERCENTAGE";

    private static final String FIELD_TYPE_CURRENCY = "FIELD_TYPE_CURRENCY";

    private static final String FIELD_TYPE_BARCODE = "FIELD_TYPE_BARCODE";

    private static final String FIELD_TYPE_AUTONUMBER = "FIELD_TYPE_AUTONUMBER";

    private static final String FIELD_TYPE_LOCATION = "FIELD_TYPE_LOCATION";

    private static final String FIELD_TYPE_DATE_TIME = "FIELD_TYPE_DATE_TIME";

    private static final String FIELD_TYPE_PHONE_NUMBER = "FIELD_TYPE_PHONE_NUMBER";

    private static final String FIELD_TYPE_EMAIL = "FIELD_TYPE_EMAIL";

    private static final String FIELD_TYPE_USER = "FIELD_TYPE_USER";

    private static final String FIELD_TYPE_REFERENCE = "FIELD_TYPE_REFERENCE";

    private static final String FIELD_TYPE_IMAGE = "FIELD_TYPE_IMAGE";

    private static final String FIELD_TYPE_ATTACHMENT = "FIELD_TYPE_ATTACHMENT";

    private static final String FIELD_TYPE_WW_GROUP = "FIELD_TYPE_WWGROUP";

    private static final String FIELD_TYPE_URL = "FIELD_TYPE_URL";

    private static final String VIEW_TYPE_GRID = "VIEW_TYPE_GRID";

    private static final String VIEW_TYPE_KANBAN = "VIEW_TYPE_KANBAN";

    private static final String VIEW_TYPE_GALLERY = "VIEW_TYPE_GALLERY";

    private static final String VIEW_TYPE_GANTT = "VIEW_TYPE_GANTT";

    private static final String VIEW_TYPE_CALENDAR = "VIEW_TYPE_CALENDAR";

    /** 字段标题：两三个字母的缩写，便于在记录 values 里引用 */
    private static final String F_TEXT = "pt";

    private static final String F_NUMBER = "pn";

    private static final String F_CHECKBOX = "pc";

    private static final String F_SINGLE = "ps";

    private static final String F_MULTI = "pm";

    private static final String F_PROGRESS = "pg";

    private static final String F_PERCENT = "pp";

    private static final String F_CURRENCY = "pcu";

    private static final String F_BARCODE = "pb";

    private static final String F_AUTO = "pa";

    private static final String F_LOCATION = "pl";

    private static final String F_DATE = "pd";

    private static final String F_PHONE = "pph";

    private static final String F_EMAIL = "pe";

    private static final String F_USER = "pu";

    private static final String F_REFERENCE = "pr";

    private static final String F_IMAGE = "pim";

    private static final String F_ATTACHMENT = "pat";

    private static final String F_WW_GROUP = "pwg";

    private static final String F_URL = "purl";

    private static final String F_TMP = "ptmp";

    private String corpId;

    private String secret;

    private String app;

    private QywxClient client;

    private SmartSheetService smartSheetService;

    private DocumentService documentService;

    private boolean keepDoc;

    private String docId;

    private String sheetId;

    private String addedSheetId;

    /** 字段标题 -&gt; field_id */
    private final Map<String, String> fieldIds = new LinkedHashMap<String, String>();

    private String recordA;

    private String recordB;

    private String recordC;

    private String gridViewId;

    private String kanbanViewId;

    private String galleryViewId;

    private String ganttViewId;

    private String calendarViewId;

    private String group1;

    private String group2;

    private Integer allRuleId;

    private Integer extraRuleId;

    @BeforeAll
    void setUp() {
        corpId = System.getenv("QYWX_CORP_ID");
        secret = System.getenv("QYWX_SECRET");
        app = System.getenv("QYWX_APP");
        if (isBlank(app)) {
            app = DEFAULT_APP;
        }
        String agentId = System.getenv("QYWX_AGENT_ID");
        if (isBlank(agentId)) {
            agentId = DEFAULT_AGENT_ID;
        }
        keepDoc = Boolean.parseBoolean(System.getenv(ENV_KEEP));
        assumeTrue(!isBlank(corpId) && !isBlank(secret), "未设置 QYWX_CORP_ID / QYWX_SECRET，跳过真实企业联调");

        ApplicationProperties application = new ApplicationProperties();
        application.setApplicationName(app);
        application.setSecret(secret);
        application.setCorpId(corpId);
        application.setAgentId(agentId);

        client = QywxClient.create(QywxConfig.builder()
                .corpId(corpId)
                .application(application)
                .build());
        smartSheetService = client.weChatManager().smartSheetService();
        documentService = client.weChatManager().documentService();
        System.out.println("[live] app=" + app + " agentId=" + agentId + " baseUrl=" + client.config().baseUrl()
                + " keepDoc=" + keepDoc);
        probeTrustedIp();
    }

    /**
     * 48002 / 48004 是凭据权限范围所致而不是 SDK 缺陷：这类错误按「跳过」处理并打出错误码，其余异常原样抛出让用例失败。
     * JUnit 5.10 只有 TestExecutionExceptionHandler 接口（方法级注解要 5.13），所以用嵌套 Extension 实现
     */
    static class PermissionDeniedHandler implements TestExecutionExceptionHandler {

        @Override
        public void handleTestExecutionException(ExtensionContext context, Throwable throwable) throws Throwable {
            WeChatException weChatException = findWeChatException(throwable);
            if (weChatException != null && PERMISSION_DENIED.contains(weChatException.getCode())) {
                String message = "[skipped] errcode=" + weChatException.getCode() + " 当前凭据无权调用：" + weChatException.getMessage();
                System.out.println(message);
                Assumptions.abort(message);
            }
            throw throwable;
        }
    }

    /**
     * 企业微信先校验调用方出口 IP（errcode 60020 不在可信 IP）再做业务校验：这里用一次最轻量的读请求提前探明，
     * 避免整组用例都报成同一个看不懂的错；非 IP 问题（例如非法 docid 的错误码）不阻断
     */
    private void probeTrustedIp() {
        try {
            documentService.getDocBaseInfo(BOGUS_DOC_ID, app);
        } catch (RuntimeException e) {
            WeChatException weChatException = findWeChatException(e);
            if (weChatException != null && "60020".equals(weChatException.getCode())) {
                fail("企业微信拒绝了本机出口 IP（errcode 60020）：" + weChatException.getMessage()
                        + "。请让企业管理员把该出口 IP 加入自建应用的可信 IP 后重跑；"
                        + "加白前只能验证取号链路，业务接口无法联调。");
            }
            System.out.println("[live] trusted-ip probe errcode=" + (weChatException == null ? "n/a" : weChatException.getCode())
                    + "，非 60020，继续执行");
        }
    }

    // ------------------------------------------------------------------
    // 10-16 子表：create_doc(doc_type=10) -> get_doc_base_info -> get_sheet -> add_sheet -> update_sheet -> delete_sheet
    // ------------------------------------------------------------------

    @Test
    @Order(10)
    void createSmartSheetForcesSmartSheetDocType() {
        CreateDocRequest request = new CreateDocRequest()
                .setDocType(DOC_TYPE_DOCUMENT)
                .setDocName(MARKER);
        CreateDocResponse response = smartSheetService.createSmartSheet(request, app);
        assertEquals(Integer.valueOf(DOC_TYPE_SMART_SHEET), request.getDocType(), "createSmartSheet 必须把 doc_type 改写为 10");
        assertNotNull(response, "create_doc 返回空");
        docId = response.getDocId();
        assertFalse(isBlank(docId), "create_doc 未返回 docid");
        assertFalse(isBlank(response.getUrl()), "create_doc 未返回 url");
        writeDocIdFile();
        System.out.println("[live] create_doc(doc_type=10) ok, docIdLength=" + docId.length()
                + " urlLength=" + (response.getUrl() == null ? 0 : response.getUrl().length()));
    }

    @Test
    @Order(11)
    void getDocBaseInfoReportsSmartSheet() {
        requireDocId();
        GetDocBaseResponse response = documentService.getDocBaseInfo(docId, app);
        DocBaseInfo info = response == null ? null : response.getDocBaseInfo();
        assertNotNull(info, "get_doc_base_info 未返回 doc_base_info");
        assertEquals(docId, info.getDocId(), "doc_base_info.docid 与创建返回的不一致");
        assertEquals(MARKER, info.getDocName(), "doc_base_info.doc_name 与创建时传入的不一致");
        assertEquals(Integer.valueOf(DOC_TYPE_SMART_SHEET), info.getDocType(), "doc_base_info.doc_type 应为 10（智能表格）");
        assertNotNull(info.getCreateTime(), "doc_base_info.create_time 为空");
        assertNotNull(info.getModifyTime(), "doc_base_info.modify_time 为空");
        System.out.println("[live] get_doc_base_info ok, docType=" + info.getDocType());
    }

    @Test
    @Order(12)
    void getSheetListsDefaultVisibleSmartSheet() {
        requireDocId();
        GetSheetRequest visibleOnly = new GetSheetRequest();
        visibleOnly.setDocId(docId);
        visibleOnly.setNeedAllTypeSheet(Boolean.FALSE);
        List<SheetInfo> visible = sheetList(smartSheetService.getSheet(visibleOnly, app));
        SheetInfo first = firstSheetByType(visible, SHEET_TYPE_SMART_SHEET);
        assertNotNull(first, "新建智能表格应默认带一个可见的 smartsheet 子表");
        sheetId = first.getSheetId();
        assertFalse(isBlank(sheetId), "默认子表没有 sheet_id");
        assertEquals(Boolean.TRUE, first.getIsVisible(), "默认子表应可见");
        assertFalse(isBlank(first.getTitle()), "默认子表没有标题");

        GetSheetRequest allTypes = new GetSheetRequest();
        allTypes.setDocId(docId);
        allTypes.setNeedAllTypeSheet(Boolean.TRUE);
        List<SheetInfo> all = sheetList(smartSheetService.getSheet(allTypes, app));
        assertTrue(size(all) >= size(visible), "need_all_type_sheet=true 的子表数不应少于 false");

        GetSheetRequest byId = new GetSheetRequest();
        byId.setDocId(docId);
        byId.setSheetId(sheetId);
        byId.setNeedAllTypeSheet(Boolean.FALSE);
        List<SheetInfo> one = sheetList(smartSheetService.getSheet(byId, app));
        assertEquals(1, size(one), "按 sheet_id 查询应只返回 1 个子表");
        assertEquals(sheetId, one.get(0).getSheetId(), "按 sheet_id 查询返回的 sheet_id 不一致");
        System.out.println("[live] get_sheet ok, visible=" + size(visible) + " all=" + size(all));
    }

    @Test
    @Order(13)
    void addSheetCreatesChildSheet() {
        requireDocId();
        AddSheetRequest request = new AddSheetRequest();
        request.setDocid(docId);
        request.setProperties(new Properties().setTitle(MARKER + "-added").setIndex(0));
        AddSheetResponse response = smartSheetService.addSheet(request, app);
        Properties properties = response == null ? null : response.getProperties();
        assertNotNull(properties, "add_sheet 未返回 properties");
        addedSheetId = properties.getSheetId();
        assertFalse(isBlank(addedSheetId), "add_sheet 未返回 sheet_id");
        assertEquals(MARKER + "-added", properties.getTitle(), "add_sheet 返回的 title 与请求不一致");
        assertEquals(Integer.valueOf(0), properties.getIndex(), "add_sheet 返回的 index 应为 0");
        System.out.println("[live] add_sheet ok, sheetIdLength=" + addedSheetId.length());
    }

    @Test
    @Order(14)
    void updateSheetRenamesChildSheet() {
        requireAddedSheetId();
        UpdateSheetRequest request = new UpdateSheetRequest();
        request.setDocId(docId);
        request.setProperties(new Properties().setSheetId(addedSheetId).setTitle(MARKER + "-renamed"));
        smartSheetService.updateSheet(request, app);

        SheetInfo sheet = sheetById(allSheets(), addedSheetId);
        assertNotNull(sheet, "update_sheet 后按 sheet_id 找不到子表");
        assertEquals(MARKER + "-renamed", sheet.getTitle(), "update_sheet 后标题未变");
        System.out.println("[live] update_sheet ok");
    }

    @Test
    @Order(15)
    void getSheetContainsAddedChildSheet() {
        requireAddedSheetId();
        GetSheetRequest byId = new GetSheetRequest();
        byId.setDocId(docId);
        byId.setSheetId(addedSheetId);
        byId.setNeedAllTypeSheet(Boolean.FALSE);
        List<SheetInfo> one = sheetList(smartSheetService.getSheet(byId, app));
        assertEquals(1, size(one), "按新增 sheet_id 查询应只返回 1 个子表");
        assertEquals(addedSheetId, one.get(0).getSheetId());
        assertEquals(SHEET_TYPE_SMART_SHEET, one.get(0).getType(), "add_sheet 新建的子表类型应为 smartsheet");

        List<SheetInfo> all = allSheets();
        assertTrue(size(all) >= 2, "新增子表后可见子表应不少于 2 个");
        assertNotNull(sheetById(all, addedSheetId), "全量子表列表里找不到新增子表");
        System.out.println("[live] get_sheet(after add_sheet) ok, sheets=" + size(all));
    }

    @Test
    @Order(16)
    void deleteSheetRemovesChildSheet() {
        requireAddedSheetId();
        String removed = addedSheetId;
        DeleteSheetRequest request = new DeleteSheetRequest();
        request.setDocId(docId);
        request.setSheetId(removed);
        smartSheetService.delSheet(request, app);
        addedSheetId = null;
        assertNull(sheetById(allSheets(), removed), "delete_sheet 后仍能查到该子表");
        System.out.println("[live] delete_sheet ok");
    }

    // ------------------------------------------------------------------
    // 20-24 字段：add_fields（19 种字段类型 + URL）-> get_fields -> update_fields -> delete_fields
    // ------------------------------------------------------------------

    @Test
    @Order(20)
    void addFieldsCreatesEverySupportedFieldType() {
        requireSheetId();
        addField(F_TEXT, FIELD_TYPE_TEXT, null);
        addField(F_NUMBER, FIELD_TYPE_NUMBER, f -> f.setPropertyNumber(numberProperty(0, false)));
        addField(F_CHECKBOX, FIELD_TYPE_CHECKBOX, f -> f.setPropertyCheckbox(checkboxProperty(false)));
        addField(F_SINGLE, FIELD_TYPE_SINGLE_SELECT, f -> f.setPropertySingleSelect(
                singleSelect(true, option("A", 1), option("B", 2))));
        addField(F_MULTI, FIELD_TYPE_SELECT, f -> f.setPropertySelect(select(option("X", 3), option("Y", 4))));
        addField(F_PROGRESS, FIELD_TYPE_PROGRESS, f -> f.setPropertyProgress(progressProperty(0)));
        addField(F_PERCENT, FIELD_TYPE_PERCENTAGE, f -> f.setPropertyPercentage(percentageProperty(1, true)));
        addField(F_CURRENCY, FIELD_TYPE_CURRENCY,
                f -> f.setPropertyCurrency(currencyProperty("CURRENCY_TYPE_CNY", 2, true)));
        addField(F_BARCODE, FIELD_TYPE_BARCODE, f -> f.setPropertyBarcode(barcodeProperty(true)));
        addField(F_AUTO, FIELD_TYPE_AUTONUMBER, f -> f.setPropertyAutoNumber(autoNumberProperty("NUMBER_TYPE_CUSTOM")));
        addField(F_LOCATION, FIELD_TYPE_LOCATION,
                f -> f.setPropertyLocation(locationProperty("LOCATION_INPUT_TYPE_MANUAL")));
        addField(F_DATE, FIELD_TYPE_DATE_TIME, f -> f.setPropertyDateTime(dateTimeProperty(DEFAULT_DATE_TIME_FORMAT, false)));
        addField(F_PHONE, FIELD_TYPE_PHONE_NUMBER, null);
        addField(F_EMAIL, FIELD_TYPE_EMAIL, null);
        addField(F_USER, FIELD_TYPE_USER, f -> f.setPropertyUser(userProperty(true, false)));
        addField(F_REFERENCE, FIELD_TYPE_REFERENCE,
                f -> f.setPropertyReference(referenceProperty(sheetId, requireFieldId(F_TEXT), true, "")));
        addField(F_IMAGE, FIELD_TYPE_IMAGE, null);
        addField(F_ATTACHMENT, FIELD_TYPE_ATTACHMENT, f -> f.setPropertyAttachment(attachmentProperty()));
        addField(F_WW_GROUP, FIELD_TYPE_WW_GROUP, f -> f.setPropertyWwGroup(wwGroupProperty()));
        assertEquals(19, fieldIds.size(), "19 种字段类型的 field_id 应全部记录在案");
        System.out.println("[live] add_fields ok, fields=" + fieldIds.size());
    }

    /**
     * 官方文档没有列出 property_url.type 的枚举值，只能用常见命名逐个探测：第一个被企业微信接受的即为合法枚举。
     * 候选全部被拒时按「跳过」处理，不让一个文档缺口挡住其余用例
     */
    @Test
    @Order(21)
    void addUrlFieldWithAcceptedLinkType() {
        requireSheetId();
        List<String> candidates = Arrays.asList("LINK_TYPE_TEXT_LINK", "LINK_TYPE_ONLY_TEXT", "LINK_TYPE_ONLY_LINK",
                "LINK_TYPE_TITLE_TEXT", "LINK_TYPE_URL", "0", "1", "2", "3");
        String urlId = null;
        String accepted = null;
        for (String candidate : candidates) {
            try {
                urlId = addField(F_URL, FIELD_TYPE_URL, f -> f.setPropertyUrl(urlProperty(candidate)));
                accepted = candidate;
                break;
            } catch (RuntimeException e) {
                WeChatException weChatException = findWeChatException(e);
                if (weChatException == null) {
                    throw e;
                }
                if (PERMISSION_DENIED.contains(weChatException.getCode())) {
                    Assumptions.abort("errcode=" + weChatException.getCode() + " 当前凭据无权新建 URL 字段，跳过");
                }
                System.out.println("[live] add_fields(Url type=" + candidate + ") rejected errcode=" + weChatException.getCode());
            }
        }
        assumeTrue(urlId != null, "所有候选 LinkType 都被企业微信拒绝，无法确认合法枚举，跳过 URL 字段相关断言");
        assertFalse(isBlank(accepted), "URL 字段已创建但未记录 LinkType");
        System.out.println("[live] add_fields(Url) ok, linkType=" + accepted);
    }

    private String addField(String title, String fieldType, Consumer<SheetField> customizer) {
        SheetField field = new SheetField().setFieldTitle(title).setFieldType(fieldType);
        if (customizer != null) {
            customizer.accept(field);
        }
        AddFieldRequest request = new AddFieldRequest();
        request.setDocId(docId);
        request.setSheetId(sheetId);
        request.setFields(Collections.singletonList(field));
        AddFieldResponse response = smartSheetService.addField(request, app);
        assertTrue(response != null && response.getFields() != null && response.getFields().size() == 1,
                "add_fields 应返回 1 个字段：" + title);
        SheetField created = response.getFields().get(0);
        assertFalse(isBlank(created.getFieldId()), "add_fields 未返回 field_id：" + title);
        assertEquals(title, created.getFieldTitle(), "返回的 field_title 与请求不一致：" + title);
        assertEquals(fieldType, created.getFieldType(), "返回的 field_type 与请求不一致：" + title);
        fieldIds.put(title, created.getFieldId());
        return created.getFieldId();
    }

    // ------------------------------------------------------------------
    // 22-24 字段读取 / 更新 / 删除
    // ------------------------------------------------------------------

    @Test
    @Order(22)
    void getFieldsReturnsEveryCreatedField() {
        requireSheetId();
        GetFieldResponse response = smartSheetService.getFields(fieldRequest(0, PAGE_LIMIT), app);
        List<SheetField> fields = fieldsOf(response);
        assertNotNull(response.getTotal(), "get_fields 未返回 total");
        assertTrue(response.getTotal() >= fieldIds.size(),
                "get_fields total=" + response.getTotal() + " 少于新建的 " + fieldIds.size() + " 个字段");
        assertEquals(Integer.valueOf(size(fields)), response.getTotal(), "get_fields 一页内 fields 数量与 total 不一致");
        for (Map.Entry<String, String> entry : fieldIds.entrySet()) {
            SheetField field = fieldByTitle(fields, entry.getKey());
            assertNotNull(field, "get_fields 未返回字段：" + entry.getKey());
            assertEquals(entry.getValue(), field.getFieldId(), "get_fields 返回的 field_id 与 add_fields 不一致：" + entry.getKey());
        }
        SheetField reference = fieldByTitle(fields, F_REFERENCE);
        assertEquals(requireFieldId(F_TEXT), reference.getPropertyReference().getFiledId(),
                "REFERENCE 字段回传的 field_id 应指向 pt 字段（SDK 需把 field_id 映射到 filedId）");
        SheetField percent = fieldByTitle(fields, F_PERCENT);
        assertEquals(Integer.valueOf(1), percent.getPropertyPercentage().getDecimalPlaces(), "PERCENTAGE decimal_places 读回不一致");
        assertEquals(Boolean.TRUE, percent.getPropertyPercentage().getUseSeparate(), "PERCENTAGE use_separate 读回不一致");
        SheetField barcode = fieldByTitle(fields, F_BARCODE);
        if (barcode.getPropertyBarcode() != null) {
            assertEquals(Boolean.TRUE, barcode.getPropertyBarcode().getMobileScanOnly(), "BARCODE mobile_scan_only 读回不一致");
        } else {
            System.out.println("[live] get_fields 未回传 BARCODE property，只校验字段本身");
        }
        SheetField date = fieldByTitle(fields, F_DATE);
        assertEquals(DEFAULT_DATE_TIME_FORMAT, date.getPropertyDateTime().getFormat(), "DATE_TIME format 读回不一致");
        assertEquals(Boolean.FALSE, date.getPropertyDateTime().getAutoFill(), "DATE_TIME auto_fill 读回不一致");
        SheetField single = fieldByTitle(fields, F_SINGLE);
        assertEquals(2, size(single.getPropertySingleSelect().getOptions()), "SINGLE_SELECT options 数量读回不一致");
        assertEquals(Boolean.TRUE, single.getPropertySingleSelect().getIsQuickAdd(), "SINGLE_SELECT is_quick_add 读回不一致");

        List<SheetField> page1 = fieldsOf(smartSheetService.getFields(fieldRequest(0, 5), app));
        List<SheetField> page2 = fieldsOf(smartSheetService.getFields(fieldRequest(5, 5), app));
        assertEquals(5, size(page1), "get_fields offset=0 limit=5 应返回 5 条");
        assertEquals(5, size(page2), "get_fields offset=5 limit=5 应返回 5 条");
        for (SheetField field : page2) {
            assertNull(fieldById(page1, field.getFieldId()), "get_fields 分页出现重复字段");
        }

        String textId = requireFieldId(F_TEXT);
        String numberId = requireFieldId(F_NUMBER);
        GetFieldRequest byIds = fieldRequest(0, PAGE_LIMIT);
        byIds.setFieldIds(Arrays.asList(textId, numberId));
        List<SheetField> byId = fieldsOf(smartSheetService.getFields(byIds, app));
        assertEquals(2, size(byId), "get_fields 按 field_ids 过滤应返回 2 条");
        assertNotNull(fieldById(byId, textId), "get_fields field_ids 过滤缺少 pt");
        assertNotNull(fieldById(byId, numberId), "get_fields field_ids 过滤缺少 pn");

        GetFieldRequest byTitles = fieldRequest(0, PAGE_LIMIT);
        byTitles.setFieldTitles(Arrays.asList(F_TEXT, F_NUMBER));
        List<SheetField> byTitle = fieldsOf(smartSheetService.getFields(byTitles, app));
        assertEquals(2, size(byTitle), "get_fields 按 field_titles 过滤应返回 2 条");
        assertEquals(textId, fieldByTitle(byTitle, F_TEXT).getFieldId(), "get_fields field_titles 过滤 pt 的 id 不一致");
        assertEquals(numberId, fieldByTitle(byTitle, F_NUMBER).getFieldId(), "get_fields field_titles 过滤 pn 的 id 不一致");

        assertEquals("2022023", weChatError(() -> smartSheetService.getFields(fieldRequest(100, 5), app)).getCode(),
                "get_fields offset 越界应返回 2022023");
        System.out.println("[live] get_fields ok, total=" + response.getTotal() + " created=" + fieldIds.size());
    }

    @Test
    @Order(23)
    void updateFieldsChangesTitleAndProperty() {
        requireSheetId();
        final String tmpId = addField(F_TMP, FIELD_TYPE_NUMBER, f -> f.setPropertyNumber(numberProperty(0, false)));
        SheetField changed = new SheetField().setFieldId(tmpId)
                .setFieldTitle(F_TMP + "-renamed")
                .setFieldType(FIELD_TYPE_NUMBER)
                .setPropertyNumber(numberProperty(2, true));
        UpdateFieldRequest request = new UpdateFieldRequest()
                .setDocId(docId)
                .setSheetId(sheetId)
                .setFields(Collections.singletonList(changed));
        UpdateFieldResponse response = smartSheetService.updateField(request, app);
        assertTrue(response != null && size(response.getFields()) == 1, "update_fields 应返回 1 个字段");
        SheetField after = fieldById(allFields(), tmpId);
        assertNotNull(after, "update_fields 后按 field_id 找不到字段");
        assertEquals(F_TMP + "-renamed", after.getFieldTitle(), "update_fields 后标题未变");
        assertEquals(Integer.valueOf(2), after.getPropertyNumber().getDecimalPlaces(), "update_fields 后 decimal_places 未变");
        assertEquals(Boolean.TRUE, after.getPropertyNumber().getUseSeparate(), "update_fields 后 use_separate 未变");
        fieldIds.remove(F_TMP);
        fieldIds.put(F_TMP + "-renamed", tmpId);
        System.out.println("[live] update_fields ok");
    }

    @Test
    @Order(24)
    void deleteFieldsRemovesField() {
        requireSheetId();
        String removed = requireFieldId(F_TMP + "-renamed");
        DeleteFieldRequest request = new DeleteFieldRequest()
                .setDocId(docId)
                .setSheetId(sheetId)
                .setFieldIds(Collections.singletonList(removed));
        smartSheetService.delField(request, app);
        fieldIds.remove(F_TMP + "-renamed");
        List<SheetField> fields = allFields();
        assertNull(fieldById(fields, removed), "delete_fields 后仍能按 field_id 查到该字段");
        assertNull(fieldByTitle(fields, F_TMP + "-renamed"), "delete_fields 后仍能按标题查到该字段");
        GetFieldRequest byId = fieldRequest(0, PAGE_LIMIT);
        byId.setFieldIds(Collections.singletonList(removed));
        assertEquals(0, size(fieldsOf(smartSheetService.getFields(byId, app))), "delete_fields 后按 field_ids 仍能查到该字段");
        System.out.println("[live] delete_fields ok");
    }

    // ------------------------------------------------------------------
    // 30-34 视图：add_view -> update_view -> get_views -> delete_views
    // ------------------------------------------------------------------

    @Test
    @Order(30)
    void addViewCreatesGridView() {
        requireSheetId();
        gridViewId = addView(MARKER + "-grid", VIEW_TYPE_GRID, null);
        System.out.println("[live] add_view(GRID) ok, viewIdLength=" + gridViewId.length());
    }

    @Test
    @Order(31)
    void updateViewChangesTitleAndFrozenCount() {
        requireSheetId();
        assumeTrue(!isBlank(gridViewId), "前置用例未创建 GRID 视图，跳过");
        ViewProperty property = new ViewProperty();
        property.setFrozenFieldCount(2);
        UpdateViewRequest request = new UpdateViewRequest()
                .setDocId(docId)
                .setSheetId(sheetId)
                .setViewId(gridViewId)
                .setViewTitle(MARKER + "-grid-renamed")
                .setProperty(property);
        UpdateViewResponse response = smartSheetService.updateView(request, app);
        View updated = response == null ? null : response.getView();
        assertNotNull(updated, "update_view 未返回 view");
        assertEquals(gridViewId, updated.getViewId(), "update_view 返回的 view_id 不一致");
        assertEquals(MARKER + "-grid-renamed", updated.getViewTitle(), "update_view 返回的 view_title 不一致");
        View after = viewById(allViews(), gridViewId);
        assertNotNull(after, "update_view 后找不到该视图");
        assertEquals(MARKER + "-grid-renamed", after.getViewTitle(), "update_view 后标题未变");
        assertEquals(VIEW_TYPE_GRID, after.getViewType(), "update_view 后类型不应改变");
        assertNotNull(after.getProperty(), "update_view 后 view.property 为空");
        assertEquals(Integer.valueOf(2), after.getProperty().getFrozenFieldCount(), "update_view 后 frozen_field_count 未变");
        System.out.println("[live] update_view ok");
    }

    @Test
    @Order(32)
    void getViewsListsAndFiltersViews() {
        requireSheetId();
        GetViewResponse all = smartSheetService.getViews(viewRequest(), app);
        List<View> views = viewsOf(all);
        assertNotNull(all.getTotal(), "get_views 未返回 total");
        assertTrue(all.getTotal() >= 2, "新建 GRID 视图后 get_views total 应不少于 2，实际=" + all.getTotal());
        assertEquals(Integer.valueOf(size(views)), all.getTotal(), "get_views 一页内 views 数量与 total 不一致");
        boolean hasDefaultGrid = false;
        for (View view : views) {
            if (VIEW_TYPE_GRID.equals(view.getViewType())
                    && (gridViewId == null || !gridViewId.equals(view.getViewId()))) {
                hasDefaultGrid = true;
                break;
            }
        }
        assertTrue(hasDefaultGrid, "get_views 应包含子表默认自带的 GRID 视图");

        if (!isBlank(gridViewId)) {
            assertNotNull(viewById(views, gridViewId), "get_views 全量里找不到新建的 GRID 视图");
            GetViewRequest one = viewRequest(gridViewId);
            one.setLimit(1);
            GetViewResponse filtered = smartSheetService.getViews(one, app);
            assertEquals(Integer.valueOf(1), filtered.getTotal(), "按 view_ids 过滤应 total=1");
            List<View> filteredViews = viewsOf(filtered);
            assertEquals(1, size(filteredViews), "按 view_ids 过滤应只返回 1 条");
            assertEquals(gridViewId, filteredViews.get(0).getViewId(), "按 view_ids 过滤返回的 view_id 不一致");
        }

        GetViewResponse missing = smartSheetService.getViews(viewRequest("no-such-view-" + STAMP), app);
        assertEquals(0, size(viewsOf(missing)), "按不存在的 view_ids 查询不应返回视图");
        System.out.println("[live] get_views ok, total=" + all.getTotal());
    }

    @Test
    @Order(33)
    void addViewCreatesEveryViewType() {
        requireSheetId();
        kanbanViewId = addView(MARKER + "-kanban", VIEW_TYPE_KANBAN, null);
        galleryViewId = addView(MARKER + "-gallery", VIEW_TYPE_GALLERY, null);
        String dateId = requireFieldId(F_DATE);
        assertEquals("2022032", weChatError(() -> addView(MARKER + "-gantt", VIEW_TYPE_GANTT, null)).getCode(),
                "GANTT 视图缺少日期字段配置应返回 2022032");
        assertEquals("2022032", weChatError(() -> addView(MARKER + "-calendar", VIEW_TYPE_CALENDAR, null)).getCode(),
                "CALENDAR 视图缺少日期字段配置应返回 2022032");
        ganttViewId = addView(MARKER + "-gantt", VIEW_TYPE_GANTT, r -> r.setPropertyGantt(ganttRange(dateId)));
        calendarViewId = addView(MARKER + "-calendar", VIEW_TYPE_CALENDAR, r -> r.setPropertyCalendar(calendarRange(dateId)));
        List<View> views = allViews();
        assertEquals(VIEW_TYPE_KANBAN, viewById(views, kanbanViewId).getViewType(), "KANBAN 视图类型读回不一致");
        assertEquals(VIEW_TYPE_GALLERY, viewById(views, galleryViewId).getViewType(), "GALLERY 视图类型读回不一致");
        assertEquals(VIEW_TYPE_GANTT, viewById(views, ganttViewId).getViewType(), "GANTT 视图类型读回不一致");
        assertEquals(VIEW_TYPE_CALENDAR, viewById(views, calendarViewId).getViewType(), "CALENDAR 视图类型读回不一致");
        System.out.println("[live] add_view(KANBAN/GALLERY/GANTT/CALENDAR) ok");
    }

    @Test
    @Order(34)
    void deleteViewsRemovesViews() {
        requireSheetId();
        assumeTrue(!isBlank(ganttViewId) && !isBlank(calendarViewId), "前置用例未创建 GANTT / CALENDAR 视图，跳过");
        final String removedGantt = ganttViewId;
        final String removedCalendar = calendarViewId;
        DeleteViewRequest request = new DeleteViewRequest()
                .setDocId(docId)
                .setSheetId(sheetId)
                .setViewIds(Arrays.asList(removedGantt, removedCalendar));
        smartSheetService.delView(request, app);
        ganttViewId = null;
        calendarViewId = null;
        List<View> views = allViews();
        assertNull(viewById(views, removedGantt), "delete_views 后仍能查到 GANTT 视图");
        assertNull(viewById(views, removedCalendar), "delete_views 后仍能查到 CALENDAR 视图");
        assertTrue(size(views) >= 2, "删除 2 个视图后剩余视图应不少于 2 个");

        DeleteViewRequest again = new DeleteViewRequest()
                .setDocId(docId)
                .setSheetId(sheetId)
                .setViewIds(Arrays.asList(removedGantt, removedCalendar));
        assertEquals("2000063", weChatError(() -> smartSheetService.delView(again, app)).getCode(), "重复删除视图应返回 2000063");

        DeleteViewRequest bogus = new DeleteViewRequest()
                .setDocId(docId)
                .setSheetId(sheetId)
                .setViewIds(Collections.singletonList("no-such-view-" + STAMP));
        assertEquals("2000063", weChatError(() -> smartSheetService.delView(bogus, app)).getCode(), "删除不存在的视图应返回 2000063");
        System.out.println("[live] delete_views ok, remaining=" + size(views));
    }

    private String addView(String title, String viewType, Consumer<AddViewRequest> customizer) {
        AddViewRequest request = new AddViewRequest()
                .setDocId(docId)
                .setSheetId(sheetId)
                .setViewTitle(title)
                .setViewType(viewType);
        if (customizer != null) {
            customizer.accept(request);
        }
        AddViewResponse response = smartSheetService.addView(request, app);
        View view = response == null ? null : response.getView();
        assertNotNull(view, "add_view 未返回 view：" + title);
        assertFalse(isBlank(view.getViewId()), "add_view 未返回 view_id：" + title);
        assertEquals(title, view.getViewTitle(), "add_view 返回的 view_title 与请求不一致：" + title);
        assertEquals(viewType, view.getViewType(), "add_view 返回的 view_type 与请求不一致：" + title);
        return view.getViewId();
    }

    /** view_ids 为空时不传，等同全量查询 */
    private GetViewRequest viewRequest(String... viewIds) {
        GetViewRequest request = new GetViewRequest();
        request.setDocId(docId);
        request.setSheetId(sheetId);
        request.setOffset(0);
        request.setLimit(PAGE_LIMIT);
        if (viewIds != null && viewIds.length > 0) {
            request.setViewIds(Arrays.asList(viewIds));
        }
        return request;
    }

    private static GanttViewProperty ganttRange(String dateFieldId) {
        GanttViewProperty property = new GanttViewProperty();
        property.setStartDateFieldId(dateFieldId);
        property.setEndDateFieldId(dateFieldId);
        return property;
    }

    private static CalendarViewProperty calendarRange(String dateFieldId) {
        CalendarViewProperty property = new CalendarViewProperty();
        property.setStartDateFieldId(dateFieldId);
        property.setEndDateFieldId(dateFieldId);
        return property;
    }

    // ------------------------------------------------------------------
    // 40-44 记录：add_records -> get_records -> update_records -> delete_records
    // ------------------------------------------------------------------

    @Test
    @Order(40)
    void addRecordsCreatesRecordsWithEveryValueShape() {
        requireSheetId();
        Map<String, Object> valuesA = new LinkedHashMap<String, Object>();
        valuesA.put(F_TEXT, Collections.singletonList(cellText("文本A")));
        valuesA.put(F_NUMBER, 3);
        valuesA.put(F_CHECKBOX, Boolean.TRUE);
        valuesA.put(F_SINGLE, Collections.singletonList(cellOption("A")));
        valuesA.put(F_MULTI, Arrays.asList(cellOption("X"), cellOption("Y")));
        valuesA.put(F_PROGRESS, 0.5);
        valuesA.put(F_PERCENT, 0.25);
        valuesA.put(F_CURRENCY, 12.5);
        valuesA.put(F_BARCODE, "ABC123");
        valuesA.put(F_DATE, "1700000000000");
        valuesA.put(F_PHONE, "13800000000");
        valuesA.put(F_EMAIL, "live-" + STAMP + "@example.com");
        valuesA.put(F_LOCATION, Collections.singletonList(locationValue()));
        Map<String, Object> valuesB = new LinkedHashMap<String, Object>();
        valuesB.put(F_TEXT, Collections.singletonList(cellText("文本B")));
        valuesB.put(F_NUMBER, 2);
        AddRecordRequest request = new AddRecordRequest()
                .setDocId(docId)
                .setSheetId(sheetId)
                .setKeyType(KEY_TYPE_FIELD_TITLE)
                .setRecords(Arrays.asList(record(null, valuesA), record(null, valuesB)));
        AddRecordResponse response = smartSheetService.addRecords(request, app);
        List<SheetRecord> created = response == null ? null : response.getRecords();
        assertEquals(2, size(created), "add_records 应返回 2 条记录");
        recordA = created.get(0).getRecordId();
        recordB = created.get(1).getRecordId();
        assertFalse(isBlank(recordA), "add_records 未返回第 1 条 record_id");
        assertFalse(isBlank(recordB), "add_records 未返回第 2 条 record_id");

        List<SheetRecord> records = allRecords();
        SheetRecord a = recordById(records, recordA);
        assertNotNull(a, "get_records 找不到新增的记录 A");
        assertEquals("文本A", textOf(valueOf(a, F_TEXT)), "TEXT 值读回不一致");
        assertEquals(Double.valueOf(3.0), doubleOf(valueOf(a, F_NUMBER)), "NUMBER 值读回不一致");
        assertEquals(Boolean.TRUE, valueOf(a, F_CHECKBOX), "CHECKBOX 值读回不一致");
        assertEquals("A", textOf(valueOf(a, F_SINGLE)), "SINGLE_SELECT 值读回不一致");
        assertEquals(2, size(asList(valueOf(a, F_MULTI))), "SELECT 多选值读回数量不一致");
        assertEquals(Double.valueOf(0.5), doubleOf(valueOf(a, F_PROGRESS)), "PROGRESS 值读回不一致");
        assertEquals(Double.valueOf(0.25), doubleOf(valueOf(a, F_PERCENT)), "PERCENTAGE 值读回不一致");
        assertEquals(Double.valueOf(12.5), doubleOf(valueOf(a, F_CURRENCY)), "CURRENCY 值读回不一致");
        assertEquals("ABC123", textOf(valueOf(a, F_BARCODE)), "BARCODE 值读回不一致");
        assertFalse(isBlank(textOf(valueOf(a, F_DATE))), "DATE_TIME 值读回为空");
        assertEquals("13800000000", textOf(valueOf(a, F_PHONE)), "PHONE_NUMBER 值读回不一致");
        assertEquals("live-" + STAMP + "@example.com", textOf(valueOf(a, F_EMAIL)), "EMAIL 值读回不一致");
        assertEquals("广州塔", firstTitleValue(valueOf(a, F_LOCATION)), "LOCATION 标题读回不一致");
        SheetRecord b = recordById(records, recordB);
        assertNotNull(b, "get_records 找不到新增的记录 B");
        assertEquals("文本B", textOf(valueOf(b, F_TEXT)), "记录 B 的 TEXT 值读回不一致");
        assertEquals(Double.valueOf(2.0), doubleOf(valueOf(b, F_NUMBER)), "记录 B 的 NUMBER 值读回不一致");
        assertNull(valueOf(b, F_CHECKBOX), "未赋值的 CHECKBOX 不应出现在 values 里");

        Map<String, Object> valuesC = new LinkedHashMap<String, Object>();
        valuesC.put(F_TEXT, Collections.singletonList(cellText("文本C")));
        valuesC.put(F_REFERENCE, Collections.singletonList(recordA));
        AddRecordRequest requestC = new AddRecordRequest()
                .setDocId(docId)
                .setSheetId(sheetId)
                .setKeyType(KEY_TYPE_FIELD_TITLE)
                .setRecords(Collections.singletonList(record(null, valuesC)));
        List<SheetRecord> createdC = smartSheetService.addRecords(requestC, app).getRecords();
        assertEquals(1, size(createdC), "第二次 add_records 应返回 1 条记录");
        recordC = createdC.get(0).getRecordId();
        assertFalse(isBlank(recordC), "add_records 未返回记录 C 的 record_id");
        SheetRecord c = recordById(allRecords(), recordC);
        assertNotNull(c, "get_records 找不到新增的记录 C");
        assertEquals(recordA, textOf(valueOf(c, F_REFERENCE)), "REFERENCE 值读回不一致");
        System.out.println("[live] add_records ok, records=3");
    }

    @Test
    @Order(41)
    void getRecordsFiltersByRecordIds() {
        requireSheetId();
        assumeTrue(!isBlank(recordA) && !isBlank(recordB) && !isBlank(recordC), "前置用例未创建记录，跳过");
        GetRecordResponse filtered = smartSheetService.getRecords(recordRequest(recordA, "no-such-record-" + STAMP), app);
        List<SheetRecord> filteredRecords = recordsOf(filtered);
        assertEquals(1, size(filteredRecords), "按 record_ids 过滤应只返回 1 条");
        assertEquals(recordA, filteredRecords.get(0).getRecordId(), "按 record_ids 过滤返回的 record_id 不一致");
        // 实测 total 按传入的 record_ids 数量计数（含不存在的 id），可能大于实际返回的记录数，只要求不小于返回数
        assertTrue(filtered.getTotal() != null && filtered.getTotal() >= size(filteredRecords),
                "按 record_ids 过滤的 total 应不小于实际返回数，total=" + filtered.getTotal());

        List<SheetRecord> all = allRecords();
        assertTrue(size(all) >= 3, "新增 3 条记录后 get_records 应不少于 3 条，实际=" + size(all));
        assertNotNull(recordById(all, recordA), "get_records 全量里找不到记录 A");
        assertNotNull(recordById(all, recordB), "get_records 全量里找不到记录 B");
        assertNotNull(recordById(all, recordC), "get_records 全量里找不到记录 C");
        GetRecordRequest emptyIds = recordPage(0, PAGE_LIMIT);
        emptyIds.setRecordIds(Collections.<String>emptyList());
        assertEquals(size(all), size(recordsOf(smartSheetService.getRecords(emptyIds, app))),
                "record_ids 传空列表应等同不过滤");
        GetRecordResponse noFilter = smartSheetService.getRecords(recordPage(0, PAGE_LIMIT), app);
        assertEquals(Integer.valueOf(size(recordsOf(noFilter))), noFilter.getTotal(), "无过滤条件的 get_records 一页内数量应与 total 一致");
        System.out.println("[live] get_records(record_ids) ok, total=" + noFilter.getTotal());
    }

    @Test
    @Order(42)
    void getRecordsSupportsKeyTypeFieldIdsTitlesAndSort() {
        requireSheetId();
        assumeTrue(!isBlank(recordA) && !isBlank(recordB) && !isBlank(recordC), "前置用例未创建记录，跳过");
        final String textId = requireFieldId(F_TEXT);
        final String numberId = requireFieldId(F_NUMBER);
        final String checkboxId = requireFieldId(F_CHECKBOX);

        GetRecordRequest byIds = recordRequest(recordA);
        byIds.setKeyType(KEY_TYPE_FIELD_ID);
        byIds.setFieldIds(Arrays.asList(textId, numberId));
        SheetRecord byId = recordById(recordsOf(smartSheetService.getRecords(byIds, app)), recordA);
        assertNotNull(byId, "FIELD_ID 方式读不到记录 A");
        assertNotNull(valueOf(byId, textId), "FIELD_ID 方式应按字段 id 返回 pt 的值");
        assertNull(valueOf(byId, F_TEXT), "FIELD_ID 方式不应再按字段标题 pt 返回值");
        assertNull(valueOf(byId, checkboxId), "FIELD_ID 方式不应返回未请求的 pc 字段");
        assertEquals("文本A", textOf(valueOf(byId, textId)), "FIELD_ID 方式读回的 pt 文本不一致");
        assertEquals(Double.valueOf(3.0), doubleOf(valueOf(byId, numberId)), "FIELD_ID 方式读回的 pn 数值不一致");

        GetRecordRequest byTitles = recordRequest(recordA);
        byTitles.setFieldTitles(Arrays.asList(F_TEXT, F_NUMBER));
        SheetRecord byTitle = recordById(recordsOf(smartSheetService.getRecords(byTitles, app)), recordA);
        assertNotNull(byTitle, "FIELD_TITLE 方式读不到记录 A");
        assertEquals("文本A", textOf(valueOf(byTitle, F_TEXT)), "FIELD_TITLE 方式读回的 pt 文本不一致");
        assertNull(valueOf(byTitle, F_CHECKBOX), "FIELD_TITLE 方式不应返回未请求的 pc 字段");

        GetRecordRequest desc = recordPage(0, PAGE_LIMIT);
        desc.setSort(Collections.singletonList(sortInfo(F_NUMBER, true)));
        List<SheetRecord> descRecords = recordsOf(smartSheetService.getRecords(desc, app));
        assertTrue(size(descRecords) >= 3, "按 pn 降序排序的记录数应不少于 3");
        // 默认子表自带 pn 为空的行：实测服务端把 null 当最大值（降序排最前、升序排最后），因此只校验 A/B 的相对顺序
        assertTrue(recordIndexOf(descRecords, recordA) < recordIndexOf(descRecords, recordB),
                "pn 降序里记录 A（pn=3）应排在记录 B（pn=2）之前");
        GetRecordRequest asc = recordPage(0, PAGE_LIMIT);
        asc.setSort(Collections.singletonList(sortInfo(F_NUMBER, false)));
        List<SheetRecord> ascRecords = recordsOf(smartSheetService.getRecords(asc, app));
        assertTrue(size(ascRecords) >= 3, "按 pn 升序排序的记录数应不少于 3");
        assertTrue(recordIndexOf(ascRecords, recordB) < recordIndexOf(ascRecords, recordA),
                "pn 升序里记录 B（pn=2）应排在记录 A（pn=3）之前");

        assertEquals("2022023", weChatError(() -> smartSheetService.getRecords(recordPage(1000, 10), app)).getCode(),
                "get_records offset 越界应返回 2022023");
        System.out.println("[live] get_records(key_type/sort) ok");
    }

    @Test
    @Order(43)
    void updateRecordsByFieldTitleAndFieldId() {
        requireSheetId();
        assumeTrue(!isBlank(recordA) && !isBlank(recordC), "前置用例未创建记录，跳过");
        Map<String, Object> valuesA = new LinkedHashMap<String, Object>();
        valuesA.put(F_NUMBER, 9);
        valuesA.put(F_TEXT, Collections.singletonList(cellText("文本A-更新")));
        valuesA.put(F_SINGLE, Collections.emptyList());
        valuesA.put(F_EMAIL, "");
        UpdateRecordRequest requestA = new UpdateRecordRequest()
                .setDocId(docId)
                .setSheetId(sheetId)
                .setKeyType(KEY_TYPE_FIELD_TITLE)
                .setRecords(Collections.singletonList(record(recordA, valuesA)));
        UpdateRecordResponse responseA = smartSheetService.updateRecords(requestA, app);
        assertEquals(1, size(responseA == null ? null : responseA.getRecords()), "update_records 应返回 1 条记录");
        SheetRecord a = recordById(allRecords(), recordA);
        assertNotNull(a, "update_records 后找不到记录 A");
        assertEquals(Double.valueOf(9.0), doubleOf(valueOf(a, F_NUMBER)), "update_records 后 pn 未变");
        assertEquals("文本A-更新", textOf(valueOf(a, F_TEXT)), "update_records 后 pt 未变");
        assertNull(valueOf(a, F_SINGLE), "update_records 置空单选后 ps 仍有值");
        // 实测置空邮箱读回的是空字符串而不是消失：null 或空串都算已清空
        Object clearedEmailA = valueOf(a, F_EMAIL);
        assertTrue(clearedEmailA == null || (clearedEmailA instanceof String && ((String) clearedEmailA).isEmpty()),
                "update_records 置空邮箱后 pe 仍有非空值");

        final String barcodeId = requireFieldId(F_BARCODE);
        final String checkboxId = requireFieldId(F_CHECKBOX);
        final String emailId = requireFieldId(F_EMAIL);
        Map<String, Object> valuesC = new LinkedHashMap<String, Object>();
        valuesC.put(barcodeId, "XYZ789");
        valuesC.put(checkboxId, Boolean.TRUE);
        valuesC.put(emailId, "");
        UpdateRecordRequest requestC = new UpdateRecordRequest()
                .setDocId(docId)
                .setSheetId(sheetId)
                .setKeyType(KEY_TYPE_FIELD_ID)
                .setRecords(Collections.singletonList(record(recordC, valuesC)));
        smartSheetService.updateRecords(requestC, app);
        SheetRecord c = recordById(allRecords(), recordC);
        assertNotNull(c, "FIELD_ID 方式更新后找不到记录 C");
        assertEquals("XYZ789", textOf(valueOf(c, F_BARCODE)), "FIELD_ID 方式更新后 pb 未变");
        assertEquals(Boolean.TRUE, valueOf(c, F_CHECKBOX), "FIELD_ID 方式更新后 pc 未变");
        Object clearedEmailC = valueOf(c, F_EMAIL);
        assertTrue(clearedEmailC == null || (clearedEmailC instanceof String && ((String) clearedEmailC).isEmpty()),
                "FIELD_ID 方式置空邮箱后 pe 仍有非空值");

        UpdateRecordRequest bogusRecord = new UpdateRecordRequest()
                .setDocId(docId)
                .setSheetId(sheetId)
                .setKeyType(KEY_TYPE_FIELD_TITLE)
                .setRecords(Collections.singletonList(record("no-such-record-" + STAMP, valuesA)));
        assertEquals("2022003", weChatError(() -> smartSheetService.updateRecords(bogusRecord, app)).getCode(),
                "update_records 不存在的 record_id 应返回 2022003");
        Map<String, Object> bogusValues = new LinkedHashMap<String, Object>();
        bogusValues.put("no-such-field-" + STAMP, 1);
        UpdateRecordRequest bogusField = new UpdateRecordRequest()
                .setDocId(docId)
                .setSheetId(sheetId)
                .setKeyType(KEY_TYPE_FIELD_TITLE)
                .setRecords(Collections.singletonList(record(recordA, bogusValues)));
        assertEquals("2022004", weChatError(() -> smartSheetService.updateRecords(bogusField, app)).getCode(),
                "update_records 不存在的字段标题应返回 2022004");
        System.out.println("[live] update_records ok");
    }

    @Test
    @Order(44)
    void deleteRecordsRemovesRecords() {
        requireSheetId();
        assumeTrue(!isBlank(recordA) && !isBlank(recordB) && !isBlank(recordC), "前置用例未创建记录，跳过");
        final String removedB = recordB;
        final String removedC = recordC;
        DelRecordRequest request = new DelRecordRequest();
        request.setDocId(docId);
        request.setSheetId(sheetId);
        request.setRecordIds(Arrays.asList(removedB, removedC));
        smartSheetService.delRecords(request, app);
        recordB = null;
        recordC = null;
        List<SheetRecord> remaining = recordsOf(smartSheetService.getRecords(recordRequest(removedB, removedC, recordA), app));
        assertEquals(1, size(remaining), "delete_records 后按 record_ids 查询应只剩记录 A");
        assertEquals(recordA, remaining.get(0).getRecordId(), "delete_records 后剩余记录应是记录 A");

        DelRecordRequest bogus = new DelRecordRequest();
        bogus.setDocId(docId);
        bogus.setSheetId(sheetId);
        bogus.setRecordIds(Collections.singletonList("no-such-record-" + STAMP));
        assertEquals("-1", weChatError(() -> smartSheetService.delRecords(bogus, app)).getCode(),
                "delete_records 不存在的 record_id 应返回 -1");
        System.out.println("[live] delete_records ok");
    }

    // ------------------------------------------------------------------
    // 记录值与记录请求的 helper
    // ------------------------------------------------------------------

    private static CellTextValue cellText(String text) {
        return new CellTextValue().setType("text").setText(text);
    }

    private static CellOption cellOption(String text) {
        CellOption option = new CellOption();
        option.setText(text);
        return option;
    }

    private static CellLocationValue locationValue() {
        CellLocationValue value = new CellLocationValue();
        value.setId("14313005936863363130");
        value.setLatitude("23.10647");
        value.setLongitude("113.32446");
        value.setSourceType(1);
        value.setTitle("广州塔");
        return value;
    }

    private static SheetRecord record(String recordId, Map<String, Object> values) {
        return new SheetRecord().setRecordId(recordId).setValues(values);
    }

    /** 记录值有多种形态：文本 [{type,text}]、单选 {id,style,text}、地点 [{title,...}]、裸数值 / 布尔 / 字符串 */
    private static String textOf(Object value) {
        Object current = value;
        if (current instanceof List) {
            List<?> list = (List<?>) current;
            current = list.isEmpty() ? null : list.get(0);
        }
        if (current instanceof Map) {
            Map<?, ?> map = (Map<?, ?>) current;
            Object text = map.get("text");
            current = text != null ? text : map.get("title");
        }
        return current == null ? null : String.valueOf(current);
    }

    private static String firstTitleValue(Object value) {
        return textOf(value);
    }

    /** 数值字段读回可能是裸数值、单元素数组或带 text 的对象 */
    private static Double doubleOf(Object value) {
        Object current = value;
        if (current == null) {
            return null;
        }
        if (current instanceof List) {
            List<?> list = (List<?>) current;
            current = list.isEmpty() ? null : list.get(0);
        }
        if (current == null) {
            return null;
        }
        if (current instanceof Number) {
            return Double.valueOf(((Number) current).doubleValue());
        }
        if (current instanceof Map) {
            return doubleOf(textOf(current));
        }
        return Double.valueOf(Double.parseDouble(String.valueOf(current)));
    }

    @SuppressWarnings("unchecked")
    private static List<Object> asList(Object value) {
        if (value instanceof List) {
            return (List<Object>) value;
        }
        return Collections.emptyList();
    }

    /** 默认按字段标题读值，分页参数由调用方覆盖 */
    private GetRecordRequest recordPage(int offset, int limit) {
        GetRecordRequest request = new GetRecordRequest();
        request.setDocId(docId);
        request.setSheetId(sheetId);
        request.setKeyType(KEY_TYPE_FIELD_TITLE);
        request.setOffset(offset);
        request.setLimit(limit);
        return request;
    }

    private GetRecordRequest recordRequest(String... recordIds) {
        GetRecordRequest request = recordPage(0, PAGE_LIMIT);
        request.setRecordIds(Arrays.asList(recordIds));
        return request;
    }

    private static RecordSortInfo sortInfo(String fieldTitle, boolean desc) {
        RecordSortInfo info = new RecordSortInfo();
        info.setFieldTitle(fieldTitle);
        info.setDesc(desc);
        return info;
    }

    private static List<SheetRecord> recordsOf(GetRecordResponse response) {
        return response == null || response.getRecords() == null
                ? Collections.<SheetRecord>emptyList() : response.getRecords();
    }

    /** 翻页拉全量记录；total 由服务端给出，空列表或不足一页时停止 */
    private List<SheetRecord> allRecords() {
        List<SheetRecord> all = new ArrayList<SheetRecord>();
        int offset = 0;
        while (true) {
            GetRecordResponse page = smartSheetService.getRecords(recordPage(offset, PAGE_LIMIT), app);
            List<SheetRecord> records = recordsOf(page);
            all.addAll(records);
            Integer total = page == null ? null : page.getTotal();
            if (records.size() < PAGE_LIMIT || (total != null && all.size() >= total) || records.isEmpty()) {
                break;
            }
            offset += records.size();
        }
        return all;
    }

    /** 记录在列表里的下标，找不到返回 Integer.MAX_VALUE */
    private static int recordIndexOf(List<SheetRecord> records, String recordId) {
        if (records != null) {
            for (int i = 0; i < records.size(); i++) {
                if (recordId.equals(records.get(i).getRecordId())) {
                    return i;
                }
            }
        }
        return Integer.MAX_VALUE;
    }

    private static SheetRecord recordById(List<SheetRecord> records, String recordId) {
        if (records == null || isBlank(recordId)) {
            return null;
        }
        for (SheetRecord record : records) {
            if (recordId.equals(record.getRecordId())) {
                return record;
            }
        }
        return null;
    }

    private static Object valueOf(SheetRecord record, String key) {
        if (record == null || record.getValues() == null) {
            return null;
        }
        return record.getValues().get(key);
    }

    // ------------------------------------------------------------------
    // 50-53 字段编组：add_field_group -> update_field_group -> get_field_groups -> delete_field_groups
    // ------------------------------------------------------------------

    @Test
    @Order(50)
    void addFieldGroupCreatesGroups() {
        requireSheetId();
        final String textId = requireFieldId(F_TEXT);
        final String numberId = requireFieldId(F_NUMBER);
        AddFieldGroupResponse response = smartSheetService.addFieldGroup(groupRequest(MARKER + "-g1", F_TEXT, F_NUMBER), app);
        FieldGroup created = response == null ? null : response.getFieldGroup();
        assertNotNull(created, "add_field_group 未返回 field_group");
        group1 = created.getFieldGroupId();
        assertFalse(isBlank(group1), "add_field_group 未返回 field_group_id");
        assertEquals(MARKER + "-g1", created.getName(), "add_field_group 返回的 name 与请求不一致");
        assertEquals(Arrays.asList(textId, numberId), fieldIdsOf(created.getChildren()),
                "add_field_group 返回的 children 与请求不一致");
        FieldGroup saved = groupById(allFieldGroups(), group1);
        assertNotNull(saved, "get_field_groups 里找不到新建的编组 g1");
        assertEquals(MARKER + "-g1", saved.getName(), "get_field_groups 读回的 g1 名称不一致");
        assertEquals(fieldIdsOf(created.getChildren()), fieldIdsOf(saved.getChildren()), "get_field_groups 读回的 g1 成员不一致");

        AddFieldGroupResponse response2 = smartSheetService.addFieldGroup(
                groupRequest(MARKER + "-g2", F_DATE, F_PHONE, F_EMAIL), app);
        FieldGroup created2 = response2 == null ? null : response2.getFieldGroup();
        assertNotNull(created2, "add_field_group 未返回第二个 field_group");
        group2 = created2.getFieldGroupId();
        assertFalse(isBlank(group2), "add_field_group 未返回第二个 field_group_id");
        assertEquals(MARKER + "-g2", created2.getName(), "add_field_group 返回的第二个 name 与请求不一致");
        assertEquals(3, size(fieldIdsOf(created2.getChildren())), "第二个编组应包含 3 个字段");
        assertNotNull(groupById(allFieldGroups(), group2), "get_field_groups 里找不到新建的编组 g2");
        System.out.println("[live] add_field_group ok, groups=2");
    }

    @Test
    @Order(51)
    void updateFieldGroupRenamesAndReorders() {
        requireSheetId();
        assumeTrue(!isBlank(group1), "前置用例未创建编组 g1，跳过");
        final String numberId = requireFieldId(F_NUMBER);
        UpdateFieldGroupResponse response = smartSheetService.updateFieldGroup(
                updateGroupRequest(group1, MARKER + "-g1-renamed", F_NUMBER), app);
        FieldGroup updated = response == null ? null : response.getFieldGroup();
        assertNotNull(updated, "update_field_group 未返回 field_group");
        assertEquals(group1, updated.getFieldGroupId(), "update_field_group 返回的 field_group_id 不一致");
        assertEquals(MARKER + "-g1-renamed", updated.getName(), "update_field_group 返回的 name 与请求不一致");
        assertEquals(Collections.singletonList(numberId), fieldIdsOf(updated.getChildren()),
                "update_field_group 返回的 children 与请求不一致");
        FieldGroup saved = groupById(allFieldGroups(), group1);
        assertNotNull(saved, "update_field_group 后 get_field_groups 找不到 g1");
        assertEquals(MARKER + "-g1-renamed", saved.getName(), "update_field_group 后名称未变");
        assertEquals(Collections.singletonList(numberId), fieldIdsOf(saved.getChildren()), "update_field_group 后成员未变");
        assertEquals(MARKER + "-g2", groupById(allFieldGroups(), group2).getName(), "update_field_group 不应影响 g2");
        System.out.println("[live] update_field_group ok");
    }

    @Test
    @Order(52)
    void getFieldGroupsListsAndPaginates() throws InterruptedException {
        requireSheetId();
        assumeTrue(!isBlank(group1) && !isBlank(group2), "前置用例未创建两个编组，跳过");
        GetFieldGroupsResponse all = smartSheetService.getFieldGroups(fieldGroupsRequest(0, PAGE_LIMIT), app);
        List<FieldGroup> groups = fieldGroupsOf(all);
        assertNotNull(all.getTotal(), "get_field_groups 未返回 total");
        assertTrue(all.getTotal() >= 2, "新建 2 个编组后 get_field_groups total 应不少于 2，实际=" + all.getTotal());
        assertEquals(Integer.valueOf(size(groups)), all.getTotal(), "get_field_groups 一页内数量与 total 不一致");
        assertNotNull(groupById(groups, group1), "get_field_groups 全量里找不到 g1");
        assertNotNull(groupById(groups, group2), "get_field_groups 全量里找不到 g2");

        GetFieldGroupsResponse page1 = smartSheetService.getFieldGroups(fieldGroupsRequest(0, 1), app);
        assertEquals(1, size(fieldGroupsOf(page1)), "get_field_groups offset=0 limit=1 应返回 1 条");
        // 刚更新过编组时服务端分组顺序可能短暂不稳定：第一页与第二页重复就稍等后重读第二页
        List<FieldGroup> page2Groups = fieldGroupsOf(smartSheetService.getFieldGroups(fieldGroupsRequest(1, 1), app));
        for (int retry = 0; retry < 3 && !page2Groups.isEmpty()
                && page2Groups.get(0).getFieldGroupId().equals(fieldGroupsOf(page1).get(0).getFieldGroupId()); retry++) {
            Thread.sleep(1000);
            page2Groups = fieldGroupsOf(smartSheetService.getFieldGroups(fieldGroupsRequest(1, 1), app));
        }
        assertEquals(1, size(page2Groups), "get_field_groups offset=1 limit=1 应返回 1 条");
        assertNotEquals(fieldGroupsOf(page1).get(0).getFieldGroupId(), page2Groups.get(0).getFieldGroupId(),
                "get_field_groups 分页出现重复编组");
        // 官方未写明 offset 越界是返回空页还是错误码：两种都接受，只记录实测结果
        try {
            assertEquals(0, size(fieldGroupsOf(smartSheetService.getFieldGroups(fieldGroupsRequest(100, 1), app))),
                    "get_field_groups offset 越界不应返回编组");
            System.out.println("[live] get_field_groups offset 越界返回空页");
        } catch (RuntimeException e) {
            WeChatException weChatException = findWeChatException(e);
            if (weChatException == null) {
                throw e;
            }
            System.out.println("[live] get_field_groups offset 越界 errcode=" + weChatException.getCode());
        }
        System.out.println("[live] get_field_groups ok, total=" + all.getTotal());
    }

    @Test
    @Order(53)
    void deleteFieldGroupsRemovesGroup() {
        requireSheetId();
        assumeTrue(!isBlank(group2), "前置用例未创建编组 g2，跳过");
        final String removed = group2;
        DeleteFieldGroupsRequest request = new DeleteFieldGroupsRequest();
        request.setDocId(docId);
        request.setSheetId(sheetId);
        request.setFieldGroupIds(Collections.singletonList(removed));
        smartSheetService.delFieldGroups(request, app);
        group2 = null;
        assertNull(groupById(allFieldGroups(), removed), "delete_field_groups 后仍能查到该编组");
        assertNotNull(groupById(allFieldGroups(), group1), "delete_field_groups 不应影响 g1");
        System.out.println("[live] delete_field_groups ok");
    }

    @Test
    @Order(54)
    void parameterValidationRejectsInvalidRequests() {
        String fieldId = "field-id-" + STAMP;
        // add_field_group
        AddFieldGroupRequest noDoc = groupRequest(MARKER + "-x", F_TEXT);
        noDoc.setDocId(null);
        assertParamCheck(() -> smartSheetService.addFieldGroup(noDoc, app), "add_field_group 缺 docid");
        AddFieldGroupRequest noSheet = groupRequest(MARKER + "-x", F_TEXT);
        noSheet.setSheetId(null);
        assertParamCheck(() -> smartSheetService.addFieldGroup(noSheet, app), "add_field_group 缺 sheet_id");
        assertParamCheck(() -> smartSheetService.addFieldGroup(groupRequest(null, F_TEXT), app), "add_field_group 缺 name");
        AddFieldGroupRequest noChildId = groupRequest(MARKER + "-x", F_TEXT);
        noChildId.getChildren().get(0).setFieldId(null);
        assertParamCheck(() -> smartSheetService.addFieldGroup(noChildId, app), "add_field_group 缺 child.field_id");
        AddFieldGroupRequest tooMany = new AddFieldGroupRequest();
        tooMany.setDocId(docId);
        tooMany.setSheetId(sheetId);
        tooMany.setName(MARKER + "-x");
        tooMany.setChildren(fieldGroupChildren(Collections.nCopies(151, fieldId).toArray(new String[0])));
        assertParamCheck(() -> smartSheetService.addFieldGroup(tooMany, app), "add_field_group children 超过 150");

        // update_field_group
        assertParamCheck(() -> smartSheetService.updateFieldGroup(updateGroupRequest(null, MARKER + "-x"), app),
                "update_field_group 缺 field_group_id");
        assertParamCheck(() -> smartSheetService.updateFieldGroup(updateGroupRequest("group-id-" + STAMP, null), app),
                "update_field_group name 与 children 都为空");

        // delete_field_groups
        DeleteFieldGroupsRequest noIds = new DeleteFieldGroupsRequest();
        noIds.setDocId(docId);
        noIds.setSheetId(sheetId);
        assertParamCheck(() -> smartSheetService.delFieldGroups(noIds, app), "delete_field_groups 缺 ids");
        DeleteFieldGroupsRequest emptyIds = new DeleteFieldGroupsRequest();
        emptyIds.setDocId(docId);
        emptyIds.setSheetId(sheetId);
        emptyIds.setFieldGroupIds(Collections.<String>emptyList());
        assertParamCheck(() -> smartSheetService.delFieldGroups(emptyIds, app), "delete_field_groups ids 为空列表");
        DeleteFieldGroupsRequest noSheetDelete = new DeleteFieldGroupsRequest();
        noSheetDelete.setDocId(docId);
        noSheetDelete.setFieldGroupIds(Collections.singletonList("group-id-" + STAMP));
        assertParamCheck(() -> smartSheetService.delFieldGroups(noSheetDelete, app), "delete_field_groups 缺 sheet_id");

        // get_field_groups
        assertParamCheck(() -> smartSheetService.getFieldGroups(fieldGroupsRequest(-1, 10), app), "get_field_groups offset<0");
        assertParamCheck(() -> smartSheetService.getFieldGroups(fieldGroupsRequest(0, 0), app), "get_field_groups limit<1");
        GetFieldGroupsRequest noSheetGet = fieldGroupsRequest(0, 10);
        noSheetGet.setSheetId(null);
        assertParamCheck(() -> smartSheetService.getFieldGroups(noSheetGet, app), "get_field_groups 缺 sheet_id");

        // get_automation_group_chat_list
        assertParamCheck(() -> smartSheetService.getAutomationGroupChatList(
                new AutomationGroupChatListRequest().setDocId(docId).setLimit(0), app), "automation limit<1");
        assertParamCheck(() -> smartSheetService.getAutomationGroupChatList(
                new AutomationGroupChatListRequest().setDocId(docId).setLimit(201), app), "automation limit>200");
        assertParamCheck(() -> smartSheetService.getAutomationGroupChatList(
                new AutomationGroupChatListRequest().setLimit(10), app), "automation 缺 docId");
        assertParamCheck(() -> smartSheetService.getAutomationGroupChatList(
                new AutomationGroupChatListRequest().setDocId("").setLimit(10), app), "automation docId 为空串");
        System.out.println("[live] parameter validation ok");
    }

    // ------------------------------------------------------------------
    // 字段编组 helper
    // ------------------------------------------------------------------

    private AddFieldGroupRequest groupRequest(String name, String... titles) {
        String[] ids = new String[titles.length];
        for (int i = 0; i < titles.length; i++) {
            ids[i] = requireFieldId(titles[i]);
        }
        AddFieldGroupRequest request = new AddFieldGroupRequest();
        request.setDocId(docId);
        request.setSheetId(sheetId);
        request.setName(name);
        request.setChildren(fieldGroupChildren(ids));
        return request;
    }

    /** titles 为空表示不改成员，只改名（或只传 children 时 name 传 null） */
    private UpdateFieldGroupRequest updateGroupRequest(String groupId, String name, String... titles) {
        UpdateFieldGroupRequest request = new UpdateFieldGroupRequest();
        request.setDocId(docId);
        request.setSheetId(sheetId);
        request.setFieldGroupId(groupId);
        request.setName(name);
        if (titles.length > 0) {
            String[] ids = new String[titles.length];
            for (int i = 0; i < titles.length; i++) {
                ids[i] = requireFieldId(titles[i]);
            }
            request.setChildren(fieldGroupChildren(ids));
        }
        return request;
    }

    private static List<FieldGroupChild> fieldGroupChildren(String... fieldIds) {
        List<FieldGroupChild> children = new ArrayList<FieldGroupChild>();
        for (String fieldId : fieldIds) {
            FieldGroupChild child = new FieldGroupChild();
            child.setFieldId(fieldId);
            children.add(child);
        }
        return children;
    }

    private static List<String> fieldIdsOf(List<FieldGroupChild> children) {
        List<String> ids = new ArrayList<String>();
        if (children != null) {
            for (FieldGroupChild child : children) {
                ids.add(child.getFieldId());
            }
        }
        return ids;
    }

    private GetFieldGroupsRequest fieldGroupsRequest(int offset, int limit) {
        GetFieldGroupsRequest request = new GetFieldGroupsRequest();
        request.setDocId(docId);
        request.setSheetId(sheetId);
        request.setOffset(offset);
        request.setLimit(limit);
        return request;
    }

    private static List<FieldGroup> fieldGroupsOf(GetFieldGroupsResponse response) {
        return response == null || response.getFieldGroups() == null
                ? Collections.<FieldGroup>emptyList() : response.getFieldGroups();
    }

    /** 一个子表的编组数量远小于一页上限，单页读取即可视为全量 */
    private List<FieldGroup> allFieldGroups() {
        return fieldGroupsOf(smartSheetService.getFieldGroups(fieldGroupsRequest(0, PAGE_LIMIT), app));
    }

    private static FieldGroup groupById(List<FieldGroup> groups, String groupId) {
        if (groups == null || isBlank(groupId)) {
            return null;
        }
        for (FieldGroup group : groups) {
            if (groupId.equals(group.getFieldGroupId())) {
                return group;
            }
        }
        return null;
    }

    private static void assertParamCheck(Executable call, String label) {
        ParamCheckException exception = assertThrows(ParamCheckException.class, call, label + " 应抛出 ParamCheckException");
        assertFalse(isBlank(exception.getMessage()), label + " 的 ParamCheckException 应带说明");
    }

    // ------------------------------------------------------------------
    // 60-62 权限规则：get_sheet_priv -> update_sheet_priv -> create_rule -> mod_rule_member -> delete_rule
    // ------------------------------------------------------------------

    @Test
    @Order(60)
    void getSheetPrivReturnsDefaultAllMemberRule() {
        requireSheetId();
        List<SheetRule> rules = rulesOf(1);
        SheetRule all = null;
        for (SheetRule rule : rules) {
            if (rule != null && Integer.valueOf(1).equals(rule.getType())) {
                all = rule;
                break;
            }
        }
        assertNotNull(all, "type=1 应至少返回一条全员权限规则");
        allRuleId = all.getRuleId();
        assertNotNull(allRuleId, "全员权限规则没有 rule_id");
        assertEquals("全员权限", all.getName(), "默认全员权限规则的名称应为「全员权限」");
        Integer defaultPriv = privFor(all, sheetId);
        if (defaultPriv == null) {
            System.out.println("[live] get_sheet_priv(type=1) 默认全员规则未回传本表 priv");
        } else {
            assertEquals(Integer.valueOf(1), defaultPriv, "新建智能表格的默认全员权限应为 1");
        }
        System.out.println("[live] get_sheet_priv(type=1) ok, rules=" + size(rules));
    }

    @Test
    @Order(61)
    void updateSheetPrivChangesAllMemberRule() {
        requireSheetId();
        requireAllRuleId();
        final int ruleId = allRuleId;
        assertEquals("640094", weChatError(() -> smartSheetService.updateSheetPriv(privRequest(1, ruleId, MARKER + "-all", 4), app)).getCode(),
                "type=1 全员规则不能设置 name，应返回 640094");
        smartSheetService.updateSheetPriv(privRequest(1, ruleId, null, 4), app);
        // 企业微信对 type=1 全员规则做生效更新后会变更 rule_id，旧的过滤查询按旧 id 找不到规则，
        // 所以每次生效更新后都重新按全量列表取第一条 type=1 规则，并把最新 id 带进下一次更新
        SheetRule renamed = firstAllRule();
        assertNotNull(renamed, "update_sheet_priv 后找不到全员权限规则");
        assertEquals("全员权限", renamed.getName(), "type=1 全员规则仅改 priv 时名称不应变");
        assertEquals(Integer.valueOf(4), privFor(renamed, sheetId), "update_sheet_priv 后 priv 未变为 4");

        Integer renamedId = renamed.getRuleId();
        assertNotNull(renamedId, "update_sheet_priv 后全员规则没有 rule_id");
        smartSheetService.updateSheetPriv(privRequest(1, renamedId, null, 1), app);
        SheetRule restored = firstAllRule();
        assertNotNull(restored, "恢复后找不到全员权限规则");
        assertEquals("全员权限", restored.getName(), "恢复后的规则名称应为「全员权限」");
        assertEquals(Integer.valueOf(1), privFor(restored, sheetId), "恢复后的 priv 应为 1");

        Integer restoredId = restored.getRuleId();
        assertNotNull(restoredId, "恢复后全员规则没有 rule_id");
        assertEquals("640088", weChatError(() -> smartSheetService.updateSheetPriv(privRequest(1, restoredId, null, 2), app)).getCode(),
                "priv=2 不是合法取值应返回 640088");
        assertEquals("640088", weChatError(() -> smartSheetService.updateSheetPriv(privRequest(1, restoredId, null, 3), app)).getCode(),
                "priv=3 不是合法取值应返回 640088");
        SheetRule after = firstAllRule();
        assertNotNull(after, "非法 priv 请求后全员权限规则应仍在");
        assertEquals("全员权限", after.getName(), "非法 priv 请求后规则名称不应改变");
        assertEquals(Integer.valueOf(1), privFor(after, sheetId), "非法 priv 请求后 priv 不应改变");
        System.out.println("[live] update_sheet_priv ok");
    }

    @Test
    @Order(62)
    void createUpdateAndDeleteCustomRule() {
        requireSheetId();
        assertEquals("640027", weChatError(() -> rulesOf(2)).getCode(), "type=2 不带 rule_id_list 应返回 640027");

        CreateRuleRequest create = new CreateRuleRequest();
        create.setDocId(docId);
        create.setName("ss" + STAMP + "-r");
        CreateRuleResponse created = smartSheetService.createRule(create, app);
        assertNotNull(created, "create_rule 返回空");
        extraRuleId = created.getRuleId();
        assertNotNull(extraRuleId, "create_rule 未返回 rule_id");
        SheetRule rule = ruleById(rulesOf(2, extraRuleId), extraRuleId);
        assertNotNull(rule, "get_sheet_priv(type=2) 找不到新建规则");
        assertEquals("ss" + STAMP + "-r", rule.getName(), "get_sheet_priv 读回的规则名称与 create_rule 不一致");
        assertEquals(Integer.valueOf(2), rule.getType(), "自定义规则的 type 应为 2");

        smartSheetService.updateSheetPriv(privRequest(2, extraRuleId, "ss" + STAMP + "-rr", 1), app);
        SheetRule renamed = ruleById(rulesOf(2, extraRuleId), extraRuleId);
        assertNotNull(renamed, "update_sheet_priv 后找不到自定义规则");
        assertEquals("ss" + STAMP + "-rr", renamed.getName(), "update_sheet_priv 后自定义规则名称未变");
        assertEquals(Integer.valueOf(1), privFor(renamed, sheetId), "update_sheet_priv 后自定义规则 priv 应为 1");

        // 自建应用通常没有通讯录权限，拿不到真实 userid：用一个不存在的 userid 验证请求链路，接受企业微信以错误码拒绝
        ModRuleMemberRequest member = new ModRuleMemberRequest();
        member.setDocId(docId);
        member.setRuleId(extraRuleId);
        member.setAddMemberRange(memberRange("no-such-user-" + STAMP));
        try {
            smartSheetService.modRuleMember(member, app);
            System.out.println("[live] mod_rule_member ok (bogus userid accepted)");
        } catch (RuntimeException e) {
            WeChatException weChatException = findWeChatException(e);
            if (weChatException == null) {
                throw e;
            }
            if (PERMISSION_DENIED.contains(weChatException.getCode())) {
                Assumptions.abort("errcode=" + weChatException.getCode() + " 当前凭据无权修改规则成员，跳过");
            }
            System.out.println("[live] mod_rule_member rejected errcode=" + weChatException.getCode());
        }

        CreateRuleRequest noName = new CreateRuleRequest();
        noName.setDocId(docId);
        assertEquals("640027", weChatError(() -> smartSheetService.createRule(noName, app)).getCode(),
                "create_rule 缺 name 应返回 640027");

        final Integer removed = extraRuleId;
        DeleteRuleRequest delete = new DeleteRuleRequest();
        delete.setDocId(docId);
        delete.setRuleIdList(Collections.singletonList(removed));
        smartSheetService.delRule(delete, app);
        extraRuleId = null;
        assertNull(ruleById(rulesOrEmpty(2, removed), removed), "delete_rule 后仍能查到该规则");
        smartSheetService.delRule(delete, app);
        System.out.println("[live] create_rule/update_sheet_priv/mod_rule_member/delete_rule ok");
    }

    @Test
    @Order(70)
    void getAutomationGroupChatListPaginates() {
        requireSheetId();
        AutomationGroupChatListRequest request = new AutomationGroupChatListRequest().setDocId(docId).setLimit(10);
        AutomationGroupChatListResponse response = smartSheetService.getAutomationGroupChatList(request, app);
        assertNotNull(response, "get_automation_group_chat_list 返回空");
        assertNotNull(response.getHasMore(), "get_automation_group_chat_list 未返回 has_more");
        assertTrue(size(response.getChatIdList()) <= 10, "单页群聊数量不应超过 limit");
        if (Boolean.TRUE.equals(response.getHasMore())) {
            assertFalse(isBlank(response.getNextCursor()), "has_more=true 时应返回 next_cursor");
            AutomationGroupChatListRequest next = new AutomationGroupChatListRequest()
                    .setDocId(docId).setLimit(10).setCursor(response.getNextCursor());
            AutomationGroupChatListResponse page2 = smartSheetService.getAutomationGroupChatList(next, app);
            assertNotNull(page2.getHasMore(), "第二页未返回 has_more");
            assertTrue(size(page2.getChatIdList()) <= 10, "第二页群聊数量不应超过 limit");
        }
        System.out.println("[live] get_automation_group_chat_list ok, chats=" + size(response.getChatIdList())
                + " hasMore=" + response.getHasMore());
    }

    // ------------------------------------------------------------------
    // 权限规则 helper
    // ------------------------------------------------------------------

    private GetSheetPrivRequest typeRequest(int type) {
        GetSheetPrivRequest request = new GetSheetPrivRequest();
        request.setDocId(docId);
        request.setType(type);
        return request;
    }

    /** 企业微信会在 type=1 全员规则生效更新后变更 rule_id，读取时统一用全量列表取第一条 type=1 规则 */
    private SheetRule firstAllRule() {
        for (SheetRule rule : rulesOf(1)) {
            if (rule != null && Integer.valueOf(1).equals(rule.getType())) {
                return rule;
            }
        }
        return null;
    }

    /** ruleIds 为空时不传 rule_id_list（type=1 全量；type=2 必须带 id） */
    private List<SheetRule> rulesOf(int type, Integer... ruleIds) {
        GetSheetPrivRequest request = typeRequest(type);
        if (ruleIds != null && ruleIds.length > 0) {
            request.setRuleIdList(Arrays.asList(ruleIds));
        }
        return ruleList(smartSheetService.getSheetPriv(request, app));
    }

    private static List<SheetRule> ruleList(GetSheetPrivResponse response) {
        return response == null || response.getRules() == null
                ? Collections.<SheetRule>emptyList() : response.getRules();
    }

    /** 规则已删除时企业微信可能直接返回错误码：吞掉 WeChatException（权限码照旧中止），让调用方用空列表断言 */
    private List<SheetRule> rulesOrEmpty(int type, Integer... ruleIds) {
        try {
            return rulesOf(type, ruleIds);
        } catch (RuntimeException e) {
            WeChatException weChatException = findWeChatException(e);
            if (weChatException == null) {
                throw e;
            }
            if (PERMISSION_DENIED.contains(weChatException.getCode())) {
                Assumptions.abort("errcode=" + weChatException.getCode() + " 当前凭据无权读取规则，跳过");
            }
            System.out.println("[live] get_sheet_priv(type=" + type + ") rejected errcode=" + weChatException.getCode());
            return Collections.emptyList();
        }
    }

    private static SheetRule ruleById(List<SheetRule> rules, Integer ruleId) {
        if (rules == null || ruleId == null) {
            return null;
        }
        for (SheetRule rule : rules) {
            if (rule != null && ruleId.equals(rule.getRuleId())) {
                return rule;
            }
        }
        return null;
    }

    private static Integer privFor(SheetRule rule, String targetSheetId) {
        if (rule == null || rule.getPrivList() == null) {
            return null;
        }
        for (SheetPrivInfo info : rule.getPrivList()) {
            if (info != null && targetSheetId.equals(info.getSheetId())) {
                return info.getPriv();
            }
        }
        return null;
    }

    private static SheetPrivInfo privOf(String targetSheetId, int priv) {
        SheetPrivInfo info = new SheetPrivInfo();
        info.setSheetId(targetSheetId);
        info.setPriv(priv);
        return info;
    }

    private UpdateSheetPrivRequest privRequest(int type, Integer ruleId, String name, int priv) {
        UpdateSheetPrivRequest request = new UpdateSheetPrivRequest();
        request.setDocid(docId);
        request.setType(type);
        request.setRuleId(ruleId);
        request.setName(name);
        request.setPrivInfos(Collections.singletonList(privOf(sheetId, priv)));
        return request;
    }

    private static MemberRange memberRange(String... useridList) {
        MemberRange range = new MemberRange();
        range.setUseridList(Arrays.asList(useridList));
        return range;
    }

    // ------------------------------------------------------------------
    // 清理与前置条件
    // ------------------------------------------------------------------

    @AfterAll
    void tearDown() {
        if (smartSheetService == null || isBlank(docId)) {
            return;
        }
        if (keepDoc) {
            System.out.println("[live] " + ENV_KEEP + "=true，保留智能表格，docId 已写入 " + docIdFile());
            return;
        }
        final DocIdFormIdRequest request = new DocIdFormIdRequest();
        request.setDocId(docId);
        deleteQuietly("del_doc(smartsheet)", () -> documentService.delDoc(request, app));
    }

    /** docId 单独落盘，便于终端输出被脱敏后仍能取回 */
    private static File docIdFile() {
        String temp = System.getenv("TEMP");
        File directory = isBlank(temp) ? new File(System.getProperty("java.io.tmpdir")) : new File(temp);
        return new File(directory, "qywx-smartsheet-docid.txt");
    }

    private void writeDocIdFile() {
        try {
            Files.write(docIdFile().toPath(), (docId + System.lineSeparator()).getBytes(StandardCharsets.UTF_8));
        } catch (IOException e) {
            System.out.println("[live] write docId file failed: " + e.getClass().getName());
        }
    }

    private void requireDocId() {
        assumeTrue(!isBlank(docId), "前置用例未创建智能表格，跳过");
    }

    private void requireSheetId() {
        requireDocId();
        assumeTrue(!isBlank(sheetId), "前置用例未定位默认子表，跳过");
    }

    private void requireAddedSheetId() {
        requireDocId();
        assumeTrue(!isBlank(addedSheetId), "前置用例未新增子表，跳过");
    }

    private void requireAllRuleId() {
        requireSheetId();
        assumeTrue(allRuleId != null, "前置用例未读到全员权限规则，跳过");
    }

    private String requireFieldId(String title) {
        requireSheetId();
        String fieldId = fieldIds.get(title);
        assumeTrue(!isBlank(fieldId), "前置用例未创建字段 " + title + "，跳过");
        return fieldId;
    }

    private void deleteQuietly(String label, Executable action) {
        try {
            action.execute();
            System.out.println("[live] cleanup " + label + " ok");
        } catch (Throwable throwable) {
            WeChatException weChatException = findWeChatException(throwable);
            System.out.println("[live] cleanup " + label + " skipped, errcode="
                    + (weChatException == null ? throwable.getClass().getSimpleName() : weChatException.getCode()));
        }
    }

    private static WeChatException findWeChatException(Throwable throwable) {
        Throwable current = throwable;
        for (int i = 0; current != null && i < 10; i++) {
            if (current instanceof WeChatException) {
                return (WeChatException) current;
            }
            current = current.getCause();
        }
        return null;
    }

    private static boolean isBlank(String value) {
        return value == null || value.trim().isEmpty();
    }

    /** 期望企业微信返回业务错误：权限码按跳过处理，其余把 WeChatException 交给调用方断言错误码 */
    private static WeChatException weChatError(Executable call) {
        try {
            call.execute();
        } catch (Throwable throwable) {
            WeChatException weChatException = findWeChatException(throwable);
            if (weChatException == null) {
                throw new AssertionError("应抛出 WeChatException，实际为：" + throwable.getClass().getName());
            }
            if (PERMISSION_DENIED.contains(weChatException.getCode())) {
                Assumptions.abort("errcode=" + weChatException.getCode() + " 当前凭据无权调用，跳过");
            }
            return weChatException;
        }
        throw new AssertionError("应抛出 WeChatException，但调用成功返回");
    }

    private static int size(List<?> list) {
        return list == null ? 0 : list.size();
    }

    // ------------------------------------------------------------------
    // 子表 / 字段 / 视图：Service 返回值的薄封装，统一处理 null 与分页
    // ------------------------------------------------------------------

    private static List<SheetInfo> sheetList(GetSheetResponse response) {
        return response == null || response.getSheetList() == null
                ? Collections.<SheetInfo>emptyList() : response.getSheetList();
    }

    private List<SheetInfo> allSheets() {
        GetSheetRequest request = new GetSheetRequest();
        request.setDocId(docId);
        request.setNeedAllTypeSheet(Boolean.TRUE);
        return sheetList(smartSheetService.getSheet(request, app));
    }

    private static SheetInfo sheetById(List<SheetInfo> sheets, String targetSheetId) {
        for (SheetInfo sheet : sheets) {
            if (sheet != null && targetSheetId.equals(sheet.getSheetId())) {
                return sheet;
            }
        }
        return null;
    }

    /** 同类型子表可能有多张：优先取可见的，否则退回第一张匹配的。 */
    private static SheetInfo firstSheetByType(List<SheetInfo> sheets, String type) {
        SheetInfo fallback = null;
        for (SheetInfo sheet : sheets) {
            if (sheet == null || !type.equals(sheet.getType())) {
                continue;
            }
            if (Boolean.TRUE.equals(sheet.getIsVisible())) {
                return sheet;
            }
            if (fallback == null) {
                fallback = sheet;
            }
        }
        return fallback;
    }

    private GetFieldRequest fieldRequest(int offset, int limit) {
        GetFieldRequest request = new GetFieldRequest();
        request.setDocId(docId);
        request.setSheetId(sheetId);
        request.setOffset(offset);
        request.setLimit(limit);
        return request;
    }

    private static List<SheetField> fieldsOf(GetFieldResponse response) {
        return response == null || response.getFields() == null
                ? Collections.<SheetField>emptyList() : response.getFields();
    }

    /** 翻页拉全量字段：优先以 total 判定终点，total 缺失时以「不足一页」终止。 */
    private List<SheetField> allFields() {
        List<SheetField> all = new ArrayList<SheetField>();
        int offset = 0;
        while (true) {
            GetFieldResponse page = smartSheetService.getFields(fieldRequest(offset, PAGE_LIMIT), app);
            List<SheetField> fields = fieldsOf(page);
            all.addAll(fields);
            Integer total = page == null ? null : page.getTotal();
            if (fields.size() < PAGE_LIMIT || fields.isEmpty() || (total != null && all.size() >= total)) {
                break;
            }
            offset += fields.size();
        }
        return all;
    }

    private static SheetField fieldByTitle(List<SheetField> fields, String title) {
        for (SheetField field : fields) {
            if (field != null && title.equals(field.getFieldTitle())) {
                return field;
            }
        }
        return null;
    }

    private static SheetField fieldById(List<SheetField> fields, String targetFieldId) {
        for (SheetField field : fields) {
            if (field != null && targetFieldId.equals(field.getFieldId())) {
                return field;
            }
        }
        return null;
    }

    private static List<View> viewsOf(GetViewResponse response) {
        return response == null || response.getViews() == null
                ? Collections.<View>emptyList() : response.getViews();
    }

    /** get_views 不分页：单次请求即全量。 */
    private List<View> allViews() {
        return viewsOf(smartSheetService.getViews(viewRequest(), app));
    }

    private static View viewById(List<View> views, String targetViewId) {
        for (View view : views) {
            if (view != null && targetViewId.equals(view.getViewId())) {
                return view;
            }
        }
        return null;
    }

    // ------------------------------------------------------------------
    // 字段属性：DTO 是 @Data 的 void setter，统一用语句风格逐个赋值
    // ------------------------------------------------------------------

    private static NumberFieldProperty numberProperty(int decimalPlaces, boolean useSeparate) {
        NumberFieldProperty property = new NumberFieldProperty();
        property.setDecimalPlaces(decimalPlaces);
        property.setUseSeparate(useSeparate);
        return property;
    }

    private static CheckboxFieldProperty checkboxProperty(boolean checked) {
        CheckboxFieldProperty property = new CheckboxFieldProperty();
        property.setChecked(checked);
        return property;
    }

    private static SingleSelectFieldProperty singleSelect(boolean isQuickAdd, Option... options) {
        SingleSelectFieldProperty property = new SingleSelectFieldProperty();
        property.setIsQuickAdd(isQuickAdd);
        property.setOptions(Arrays.asList(options));
        return property;
    }

    private static SelectFieldProperty select(Option... options) {
        SelectFieldProperty property = new SelectFieldProperty();
        property.setOptions(Arrays.asList(options));
        return property;
    }

    private static Option option(String text, int style) {
        Option option = new Option();
        option.setText(text);
        option.setStyle(style);
        return option;
    }

    private static ProgressFieldProperty progressProperty(int decimalPlaces) {
        ProgressFieldProperty property = new ProgressFieldProperty();
        property.setDecimalPlaces(decimalPlaces);
        return property;
    }

    private static PercentageFieldProperty percentageProperty(int decimalPlaces, boolean useSeparate) {
        PercentageFieldProperty property = new PercentageFieldProperty();
        property.setDecimalPlaces(decimalPlaces);
        property.setUseSeparate(useSeparate);
        return property;
    }

    private static CurrencyFieldProperty currencyProperty(String currencyType, int decimalPlaces, boolean useSeparate) {
        CurrencyFieldProperty property = new CurrencyFieldProperty();
        property.setCurrencyType(currencyType);
        property.setDecimalPlaces(decimalPlaces);
        property.setUseSeparate(useSeparate);
        return property;
    }

    private static BarcodeFieldProperty barcodeProperty(boolean mobileScanOnly) {
        BarcodeFieldProperty property = new BarcodeFieldProperty();
        property.setMobileScanOnly(mobileScanOnly);
        return property;
    }

    private static AutoNumberFieldProperty autoNumberProperty(String type) {
        AutoNumberFieldProperty property = new AutoNumberFieldProperty();
        property.setType(type);
        return property;
    }

    private static LocationFieldProperty locationProperty(String inputType) {
        LocationFieldProperty property = new LocationFieldProperty();
        property.setInputType(inputType);
        return property;
    }

    private static DateTimeFieldProperty dateTimeProperty(String format, boolean autoFill) {
        DateTimeFieldProperty property = new DateTimeFieldProperty();
        property.setFormat(format);
        property.setAutoFill(autoFill);
        return property;
    }

    private static UserFieldProperty userProperty(boolean isMultiple, boolean isNotified) {
        UserFieldProperty property = new UserFieldProperty();
        property.setIsMultiple(isMultiple);
        property.setIsNotified(isNotified);
        return property;
    }

    /** 官方参数名是 field_id；SDK 的 Java 字段沿用历史拼写 filedId，序列化仍输出 field_id。 */
    private static ReferenceFieldProperty referenceProperty(String subId, String filedId, boolean isMultiple, String viewId) {
        ReferenceFieldProperty property = new ReferenceFieldProperty();
        property.setSubId(subId);
        property.setFiledId(filedId);
        property.setIsMultiple(isMultiple);
        property.setViewId(viewId);
        return property;
    }

    private static AttachmentFieldProperty attachmentProperty() {
        return new AttachmentFieldProperty();
    }

    private static WwGroupFieldProperty wwGroupProperty() {
        return new WwGroupFieldProperty();
    }

    private static UrlFieldProperty urlProperty(String type) {
        UrlFieldProperty property = new UrlFieldProperty();
        property.setType(type);
        return property;
    }
}
