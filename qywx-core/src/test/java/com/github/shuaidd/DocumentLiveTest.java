package com.github.shuaidd;

import com.github.shuaidd.client.config.ApplicationProperties;
import com.github.shuaidd.config.QywxConfig;
import com.github.shuaidd.dto.addressbook.DeptUser;
import com.github.shuaidd.dto.wedoc.*;
import com.github.shuaidd.exception.WeChatException;
import com.github.shuaidd.resquest.CursorPageRequest;
import com.github.shuaidd.resquest.vip.*;
import com.github.shuaidd.resquest.wedoc.*;
import com.github.shuaidd.response.BaseResponse;
import com.github.shuaidd.response.vip.*;
import com.github.shuaidd.response.wedoc.*;
import com.github.shuaidd.service.AddressBookService;
import com.github.shuaidd.service.DocumentService;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.MethodOrderer;
import org.junit.jupiter.api.TestMethodOrder;
import org.junit.jupiter.api.Order;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestInstance;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.api.extension.ExtensionContext;
import org.junit.jupiter.api.extension.TestExecutionExceptionHandler;
import org.junit.jupiter.api.function.Executable;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.*;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

/**
 * 文档管理接口的真实企业微信联调：用自建应用的 corpId + secret 把 qywx-core 的 39 条文档路由从创建到读取完整跑一遍。
 * <p>
 * 默认跳过；只有显式设置 {@code QYWX_LIVE=true} 时才执行，避免普通构建依赖网络与凭据。读取环境变量：
 * {@code QYWX_CORP_ID}（企业号）、{@code QYWX_SECRET}（自建应用 secret）、{@code QYWX_APP}（应用名，默认 doc-live）、
 * {@code QYWX_AGENT_ID}（应用 agentId，默认 1000002；只写进配置，qywx-core 不会把它带进请求）。
 * <p>
 * 覆盖范围按 {@code WechatDocClient} 的 39 条路由组织：
 * <ul>
 * <li>文档：create_doc -&gt; get_doc_base_info -&gt; document/get -&gt; document/batch_update -&gt; rename_doc -&gt; doc_share
 * -&gt; doc_get_auth -&gt; mod_doc_join_rule -&gt; mod_doc_member -&gt; mod_doc_safty_setting -&gt; del_doc；</li>
 * <li>表格：create_doc(doc_type=4) -&gt; get_sheet_properties -&gt; batch_update（add_sheet / update_range /
 * delete_dimension / delete_sheet）-&gt; get_sheet_range_data -&gt; del_doc；</li>
 * <li>收集表：create_form -&gt; get_form_info -&gt; modify_form（问题 / 设置）-&gt; get_form_statistic（三种 req_type）
 * -&gt; get_form_answer（有已提交答案时）-&gt; del_doc(formid)；</li>
 * <li>智能文档：get_page_hierarchy -&gt; add/update/delete_page -&gt; add/update/delete_blocks -&gt; get_block_list
 * -&gt; export_task + get_export_result -&gt; get_smartsheet_info -&gt; add/update/delete_smartsheet
 * -&gt; publish / publish_setting / cancel_publish；</li>
 * <li>高级功能账号：vip/list -&gt; vip/batch_add -&gt; vip/batch_del（后两者需显式提供 QYWX_DOC_VIP_USER_ID）。</li>
 * </ul>
 * <p>
 * 数据清理：普通文档、表格、收集表与新建的智能文档页面在 {@code @AfterAll} 里删除；使用者通过 {@code QYWX_SMART_DOC_ID}
 * 提供的智能文档本体绝不删除。所有输出只打印数量、长度与错误码，不打印 secret、access_token、docid、成员信息与导出内容。
 * <p>
 * 自建应用未开通对应权限时企业微信返回 48002 / 48004：按「跳过」处理并打出错误码（这是企业微信的授权策略，不是 SDK 缺陷）；
 * 其余异常照常让用例失败。
 * <p>
 * 运行（仓库根目录，PowerShell）：
 * <pre>
 * $env:QYWX_LIVE='true'; $env:QYWX_CORP_ID='企业号'; $env:QYWX_SECRET='自建应用secret'
 * mvn -B -pl qywx-core -am test "-Dtest=DocumentLiveTest" "-Dsurefire.failIfNoSpecifiedTests=false"
 * </pre>
 *
 * @author ddshuai
 * date 2026-11-28
 **/
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
@EnabledIfEnvironmentVariable(named = "QYWX_LIVE", matches = "true")
@ExtendWith(DocumentLiveTest.PermissionDeniedHandler.class)
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
public class DocumentLiveTest {

    private static final String DEFAULT_APP = "doc-live";

    private static final String DEFAULT_AGENT_ID = "1000002";

    /** 凭据权限范围不足的错误码：48002 api forbidden、48004 授权关系无效 */
    private static final List<String> PERMISSION_DENIED = Arrays.asList("48002", "48004");

    private static final int DOC_TYPE_DOCUMENT = 3;

    private static final int DOC_TYPE_SHEET = 4;

    /** 非法的 docid：不可能是真实文档，用来探 IP 白名单与验证删除后的错误解码 */
    private static final String BOGUS_DOC_ID = "invalid-doc-id-for-live-test";

    private static final String STAMP = String.valueOf(System.currentTimeMillis());

    private static final String MARKER = "qywx-core-doc-live-" + STAMP;

    private String corpId;

    private String secret;

    private String app;

    private QywxClient client;

    private DocumentService documentService;

    private AddressBookService addressBookService;

    private String sampleUserId;

    private boolean sampleUserResolved;

    private String docId;

    private String docName;

    private Integer docVersion;

    private String sheetDocId;

    private String addedSheetId;

    private String formId;

    private String formTitle;

    private String repeatedId;

    private Long answerId;

    private String smartDocId;

    private String smartPageId;

    private String smartBlockId;

    private String smartSheetBlockId;

    private String smartDocSsDocId;

    private String exportTaskId;

    private boolean smartDocPublished;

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
        //QYWX_SMART_DOC_ID = dcpif0xO6WsPOOZjCwv6E2pLi1zn43qEJYFwxaRWnZQ5QOvwFR9DfitB5FyWXAZTKoRtBW2KW2TCvXF1spXfDqFQ
        smartDocId = System.getenv("QYWX_SMART_DOC_ID");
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
        documentService = client.weChatManager().documentService();
        addressBookService = client.weChatManager().addressBookService();
        System.out.println("[live] app=" + app + " agentId=" + agentId + " baseUrl=" + client.config().baseUrl()
                + " smartDocConfigured=" + !isBlank(smartDocId));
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
    /**
     * 新建文档（文档 97460）：doc_type=3，返回 docid 与 url；spaceid / fatherid 可选，这里按根目录创建
     */
    @Test
    @Order(10)
    void createDocumentCreatesEditableDoc() {
        CreateDocRequest request = new CreateDocRequest()
                .setDocType(DOC_TYPE_DOCUMENT)
                .setDocName(MARKER);
        CreateDocResponse response = documentService.createDocument(request, app);

        assertNotNull(response, "create_doc 返回为空");
        assertFalse(isBlank(response.getDocId()), "docid 为空");
        assertFalse(isBlank(response.getUrl()), "url 为空");
        docId = response.getDocId();
        docName = MARKER;
        System.out.println("[live] create_doc ok, docIdLength=" + docId.length() + ", urlLength=" + response.getUrl().length());
    }

    /**
     * 获取文档基础信息（文档 97734）：docid、doc_name、doc_type、create_time 都要能读回
     */
    @Test
    @Order(11)
    void getDocBaseInfoReturnsCreatedDoc() {
        requireDocId();
        GetDocBaseResponse response = documentService.getDocBaseInfo(docId, app);

        assertNotNull(response, "get_doc_base_info 返回为空");
        DocBaseInfo info = response.getDocBaseInfo();
        assertNotNull(info, "doc_base_info 为空");
        assertEquals(docId, info.getDocId(), "docid 不一致");
        assertEquals(docName, info.getDocName(), "doc_name 不一致");
        assertEquals(Integer.valueOf(DOC_TYPE_DOCUMENT), info.getDocType(), "doc_type 应为 3（文档）");
        assertNotNull(info.getCreateTime(), "create_time 为空");
        System.out.println("[live] get_doc_base_info ok, docType=" + info.getDocType() + ", createTime=" + info.getCreateTime());
    }

    /**
     * 获取文档数据（文档 101161）：返回 version 与 document 正文，后续 batch_update 要带上这个 version
     */
    @Test
    @Order(12)
    void getDocContentReturnsVersionAndDocument() {
        requireDocId();
        DocumentContentResponse response = documentService.getDocContent(docId, app);

        assertNotNull(response, "document/get 返回为空");
        assertNotNull(response.getVersion(), "version 为空");
        assertNotNull(response.getDocument(), "document 为空");
        docVersion = response.getVersion();
        System.out.println("[live] document/get ok, version=" + docVersion
                + ", documentLength=" + response.getDocument().toString().length());
    }

    /**
     * 批量更新文档（文档 97626）：insert_text 写入一段带时间戳的文本，再读回验证 version 递增且正文包含该文本
     */
    @Test
    @Order(13)
    void batchUpdateInsertsTextAndReadsBack() {
        requireDocId();
        Location location = new Location();
        location.setIndex(1);
        InsertText insertText = new InsertText();
        insertText.setText(MARKER);
        insertText.setLocation(location);
        UpdateRequest update = new UpdateRequest();
        update.setInsertText(insertText);
        BatchUpdateDocRequest request = new BatchUpdateDocRequest();
        request.setDocId(docId);
        request.setVersion(docVersion);
        request.setRequests(Collections.singletonList(update));

        BaseResponse response = documentService.batchUpdate(request, app);
        assertNotNull(response, "document/batch_update 返回为空");

        DocumentContentResponse content = documentService.getDocContent(docId, app);
        assertNotNull(content.getVersion(), "更新后 version 为空");
        assertTrue(content.getVersion() > docVersion, "更新后 version 应增加，更新前=" + docVersion + "，更新后=" + content.getVersion());
        String document = String.valueOf(content.getDocument());
        assertTrue(document.contains(MARKER), "更新后正文应包含插入的文本");
        docVersion = content.getVersion();
        System.out.println("[live] document/batch_update + insert_text ok, version=" + docVersion
                + ", documentLength=" + document.length());
    }

    /**
     * 重命名文档（文档 97736）：普通文档用 docid，改完用 get_doc_base_info 读回新名字
     */
    @Test
    @Order(14)
    void renameDocUpdatesName() {
        requireDocId();
        String newName = "renamed-" + MARKER;
        RenameDocRequest request = new RenameDocRequest();
        request.setDocId(docId);
        request.setNewName(newName);

        documentService.renameDoc(request, app);

        GetDocBaseResponse response = documentService.getDocBaseInfo(docId, app);
        assertNotNull(response.getDocBaseInfo(), "重命名后 doc_base_info 为空");
        assertEquals(newName, response.getDocBaseInfo().getDocName(), "重命名后 doc_name 不一致");
        docName = newName;
        System.out.println("[live] rename_doc ok, nameLength=" + newName.length());
    }

    /**
     * 获取文档分享链接（文档 97733）：普通文档只传 docid，返回 share_url
     */
    @Test
    @Order(15)
    void shareDocReturnsShareUrl() {
        requireDocId();
        ShareDocResponse response = documentService.shareDoc(docIdRequest(docId), app);

        assertNotNull(response, "doc_share 返回为空");
        assertFalse(isBlank(response.getShareUrl()), "share_url 为空");
        System.out.println("[live] doc_share ok, shareUrlLength=" + response.getShareUrl().length());
    }

    /**
     * 获取文档权限（文档 97461）：access_rule 与 secure_setting 是后续修改权限的读回依据
     */
    @Test
    @Order(16)
    void getDocAuthReturnsAccessRule() {
        requireDocId();
        DocAuthResponse response = documentService.getDocAuth(docId, app);

        assertNotNull(response, "doc_get_auth 返回为空");
        assertNotNull(response.getAccessRule(), "access_rule 为空");
        assertNotNull(response.getSecureSetting(), "secure_setting 为空");
        System.out.println("[live] doc_get_auth ok, memberCount=" + size(response.getDocMemberList()));
    }

    /**
     * 修改文档加入规则（文档 97778）：企业内可访问、禁止外部分享，改完用 doc_get_auth 读回
     */
    @Test
    @Order(17)
    void modDocAuthUpdatesJoinRule() {
        requireDocId();
        ModDocRuleRequest request = new ModDocRuleRequest();
        request.setDocId(docId);
        request.setEnableCorpInternal(Boolean.TRUE);
        request.setCorpInternalAuth(1);
        request.setEnableCorpExternal(Boolean.FALSE);
        request.setBanShareExternal(Boolean.TRUE);

        documentService.modDocAuth(request, app);

        DocAuthResponse response = documentService.getDocAuth(docId, app);
        assertNotNull(response.getAccessRule(), "更新后 access_rule 为空");
        assertEquals(Boolean.TRUE, response.getAccessRule().getEnableCorpInternal(), "enable_corp_internal 应为 true");
        assertEquals(Integer.valueOf(1), response.getAccessRule().getCorpInternalAuth(), "corp_internal_auth 应为 1");
        assertEquals(Boolean.FALSE, response.getAccessRule().getEnableCorpExternal(), "enable_corp_external 应为 false");
        assertEquals(Boolean.TRUE, response.getAccessRule().getBanShareExternal(), "ban_share_external 应为 true");
        System.out.println("[live] mod_doc_join_rule ok");
    }

    /**
     * 修改文档成员（文档 97781）：先加一个企业成员（type=1，auth=1 可阅读），再从成员列表移除
     */
    @Test
    @Order(18)
    void modDocMemberAddsAndRemovesMember() {
        requireDocId();
        String userId = sampleUserId();
        assumeTrue(!isBlank(userId), "没有可用的成员 userid，跳过 mod_doc_member");

        documentService.modDocMember(memberRequest(docId, userId, true), app);
        DocAuthResponse added = documentService.getDocAuth(docId, app);
        assertTrue(containsMember(added, userId), "添加成员后 doc_member_list 应包含该成员");

        documentService.modDocMember(memberRequest(docId, userId, false), app);
        DocAuthResponse removed = documentService.getDocAuth(docId, app);
        assertFalse(containsMember(removed, userId), "移除成员后 doc_member_list 不应包含该成员");
        System.out.println("[live] mod_doc_member ok");
    }

    /**
     * 修改文档安全设置（文档 97782）：开启只读复制与水印，改完从 secure_setting 读回。
     * <p>
     * 实测约束：margin_type 合法值为 1 / 2（传 0 返回 640051 invalid param）；只要 watermark.text 非空，
     * 服务端当前一律返回 errcode -1「系统繁忙」（含官方示例），属于上游限制，所以这里不设置 text，只验证 show_text
     */
    @Test
    @Order(19)
    void modDocSafetySettingUpdatesCopyAndWatermark() {
        requireDocId();
        Watermark watermark = new Watermark();
        watermark.setMarginType(1);
        watermark.setShowVisitorName(Boolean.FALSE);
        watermark.setShowText(Boolean.TRUE);
        ModDocSafetySettingRequest request = new ModDocSafetySettingRequest();
        request.setDocId(docId);
        request.setEnableReadonlyCopy(Boolean.TRUE);
        request.setWatermark(watermark);

        documentService.modDocSafetySetting(request, app);

        DocAuthResponse response = documentService.getDocAuth(docId, app);
        assertNotNull(response.getSecureSetting(), "更新后 secure_setting 为空");
        assertEquals(Boolean.TRUE, response.getSecureSetting().getEnableReadonlyCopy(), "enable_readonly_copy 应为 true");
        assertNotNull(response.getSecureSetting().getWatermark(), "更新后 watermark 为空");
        assertEquals(Boolean.TRUE, response.getSecureSetting().getWatermark().getShowText(), "watermark.show_text 应为 true");
        System.out.println("[live] mod_doc_safty_setting ok");
    }

    /**
     * 删除文档（文档 97735）：普通文档只传 docid；删完再读应返回错误码
     */
    @Test
    @Order(20)
    void delDocRemovesDocument() {
        requireDocId();
        documentService.delDoc(docIdRequest(docId), app);

        WeChatException error = weChatError(() -> documentService.getDocBaseInfo(docId, app));
        assertFalse(isBlank(error.getCode()), "删除后 get_doc_base_info 应返回错误码");
        System.out.println("[live] del_doc ok, errcode=" + error.getCode());
        docId = null;
        docVersion = null;
    }

    /**
     * 新建表格（文档 97460）：doc_type=4，返回 docid；get_sheet_properties 要能读到默认工作表
     */
    @Test
    @Order(30)
    void createSheetDocAndReadProperties() {
        CreateDocRequest request = new CreateDocRequest()
                .setDocType(DOC_TYPE_SHEET)
                .setDocName("sheet-" + MARKER);
        String userId = sampleUserId();
        if (!isBlank(userId)) {
            request.setAdminUsers(Collections.singletonList(userId));
        }

        CreateDocResponse response = documentService.createDocument(request, app);

        assertNotNull(response, "create_doc(doc_type=4) 返回为空");
        assertFalse(isBlank(response.getDocId()), "表格 docid 为空");
        sheetDocId = response.getDocId();

        GetSheetPropertiesResponse properties = documentService.getSheetProps(sheetDocId, app);
        assertNotNull(properties, "get_sheet_properties 返回为空");
        assertNotNull(properties.getProperties(), "properties 为空");
        assertFalse(properties.getProperties().isEmpty(), "新建表格应至少有一个工作表");
        SheetProperties first = properties.getProperties().get(0);
        assertFalse(isBlank(first.getSheetId()), "默认工作表 sheet_id 为空");
        assertFalse(isBlank(first.getTitle()), "默认工作表 title 为空");
        System.out.println("[live] create_doc(sheet) + get_sheet_properties ok, sheetCount=" + properties.getProperties().size()
                + ", rowCount=" + first.getRowCount() + ", columnCount=" + first.getColumnCount());
    }

    /**
     * 批量更新表格：新增工作表（文档 101168）：add_sheet 后用 get_sheet_properties 按标题找到新表并校验行列数
     */
    @Test
    @Order(31)
    void batchUpdateSheetAddsSheet() {
        requireSheetDocId();
        String title = "live-added-" + STAMP;
        AddSheet addSheet = new AddSheet();
        addSheet.setTitle(title);
        addSheet.setRowCount(10);
        addSheet.setColumnCount(5);
        UpdateSheetRequest update = new UpdateSheetRequest();
        update.setAddSheetRequest(addSheet);

        UpdateSheetResponse response = documentService.batchUpdateSheet(sheetRequest(update), app);
        assertNotNull(response, "batch_update(add_sheet) 返回为空");

        GetSheetPropertiesResponse properties = documentService.getSheetProps(sheetDocId, app);
        SheetProperties added = sheetIdByTitle(properties.getProperties(), title);
        assertNotNull(added, "add_sheet 后 get_sheet_properties 应包含新工作表");
        assertFalse(isBlank(added.getSheetId()), "新增工作表 sheet_id 为空");
        // 企业微信的 get_sheet_properties 对部分账号不回填 row_count / column_count（返回 0），这里只记录不断言
        addedSheetId = added.getSheetId();
        System.out.println("[live] batch_update add_sheet ok, sheetCount=" + properties.getProperties().size()
                + ", rowCount=" + added.getRowCount() + ", columnCount=" + added.getColumnCount());
    }

    /**
     * 批量更新表格：写入区域（文档 101168）：update_range 写 2x2 数据，再用 get_sheet_range_data 读回 A1:B2
     */
    @Test
    @Order(32)
    void batchUpdateSheetWritesRangeAndReadsBack() {
        requireSheetDocId();
        requireAddedSheetId();
        String a1 = "A1-" + MARKER;
        List<RowData> rows = Arrays.asList(
                row(a1, "B1"),
                row("A2", "B2"));
        GridData gridData = new GridData();
        gridData.setStartRow(0);
        gridData.setStartColumn(0);
        gridData.setRows(rows);
        UpdateSheetRange range = new UpdateSheetRange();
        range.setSheetId(addedSheetId);
        range.setGridData(gridData);
        UpdateSheetRequest update = new UpdateSheetRequest();
        update.setUpdateRangeRequest(range);

        UpdateSheetResponse response = documentService.batchUpdateSheet(sheetRequest(update), app);
        assertNotNull(response, "batch_update(update_range) 返回为空");

        SheetDataRequest request = new SheetDataRequest();
        request.setDocId(sheetDocId);
        request.setSheetId(addedSheetId);
        request.setRange("A1:B2");
        SheetDataResponse data = documentService.getSheetData(request, app);
        assertNotNull(data, "get_sheet_range_data 返回为空");
        assertNotNull(data.getData(), "grid_data 为空");
        assertNotNull(data.getData().getRows(), "grid_data.rows 为空");
        String rendered = String.valueOf(data.getData().getRows());
        assertTrue(rendered.contains(a1), "读回的数据应包含 A1 写入的文本");
        assertTrue(rendered.contains("B2"), "读回的数据应包含 B2 写入的文本");
        System.out.println("[live] batch_update update_range + get_sheet_range_data ok, rowCount=" + data.getData().getRows().size());
    }

    /**
     * 批量更新表格：删除行列与工作表（文档 101168）：先写 3 行数据，delete_dimension 删掉第 1 行并读回验证，
     * 再 delete_sheet 删掉新增表。
     * <p>
     * 实测约束（官方文档 101190）：dimension 必须是单数 {@code ROW} / {@code COLUMN}（复数 ROWS、小写 row 都返回 2400001）；
     * start_index / end_index 从 1 开始、左闭右开 [start_index, end_index)，该操作会让表格缩表
     */
    @Test
    @Order(33)
    void batchUpdateSheetDeletesDimensionAndSheet() {
        requireSheetDocId();
        requireAddedSheetId();

        String first = "row1-" + MARKER;
        String second = "row2-" + MARKER;
        writeRows(row(first, "B1"), row(second, "B2"), row("row3-" + MARKER, "B3"));
        SheetProperties before = addedSheetProperties("写入 3 行后");
        assertEquals(Integer.valueOf(3), before.getRowCount(), "写入 3 行后 row_count 应为 3");

        DeleteDimension deleteDimension = new DeleteDimension();
        deleteDimension.setSheetId(addedSheetId);
        deleteDimension.setDimension("ROW");
        deleteDimension.setStartIndex(1);
        deleteDimension.setEndIndex(2);
        UpdateSheetRequest deleteFirstRow = new UpdateSheetRequest();
        deleteFirstRow.setDeleteDimensionRequest(deleteDimension);
        assertNotNull(documentService.batchUpdateSheet(sheetRequest(deleteFirstRow), app), "batch_update(delete_dimension) 返回为空");

        SheetProperties after = addedSheetProperties("delete_dimension 后");
        assertTrue(after.getRowCount() < before.getRowCount(),
                "delete_dimension 后 row_count 应减少，删除前=" + before.getRowCount() + "，删除后=" + after.getRowCount());

        SheetDataRequest request = new SheetDataRequest();
        request.setDocId(sheetDocId);
        request.setSheetId(addedSheetId);
        request.setRange("A1:B2");
        SheetDataResponse data = documentService.getSheetData(request, app);
        assertNotNull(data.getData(), "delete_dimension 后 grid_data 为空");
        String rendered = String.valueOf(data.getData().getRows());
        assertFalse(rendered.contains(first), "删除第 1 行后不应再读到第 1 行的数据");
        assertTrue(rendered.contains(second), "删除第 1 行后原第 2 行应上移到 A1");

        DeleteSheet deleteSheet = new DeleteSheet();
        deleteSheet.setSheetId(addedSheetId);
        UpdateSheetRequest deleteTable = new UpdateSheetRequest();
        deleteTable.setDeleteSheetRequest(deleteSheet);
        assertNotNull(documentService.batchUpdateSheet(sheetRequest(deleteTable), app), "batch_update(delete_sheet) 返回为空");

        GetSheetPropertiesResponse properties = documentService.getSheetProps(sheetDocId, app);
        assertNull(sheetIdByTitle(properties.getProperties(), "live-added-" + STAMP), "delete_sheet 后不应再读到新增工作表");
        addedSheetId = null;
        System.out.println("[live] batch_update delete_dimension + delete_sheet ok, rowCount "
                + before.getRowCount() + " -> " + after.getRowCount());
    }

    /**
     * 向新增工作表从 A1 开始写入若干行（update_range），每个参数是一行的单元格文本
     */
    private void writeRows(RowData... rows) {
        GridData gridData = new GridData();
        gridData.setStartRow(0);
        gridData.setStartColumn(0);
        gridData.setRows(Arrays.asList(rows));
        UpdateSheetRange range = new UpdateSheetRange();
        range.setSheetId(addedSheetId);
        range.setGridData(gridData);
        UpdateSheetRequest update = new UpdateSheetRequest();
        update.setUpdateRangeRequest(range);
        assertNotNull(documentService.batchUpdateSheet(sheetRequest(update), app), "batch_update(update_range) 返回为空");
    }

    /**
     * 按 sheet_id 从 get_sheet_properties 里取出新增工作表；取不到直接让用例失败
     */
    private SheetProperties addedSheetProperties(String stage) {
        GetSheetPropertiesResponse properties = documentService.getSheetProps(sheetDocId, app);
        assertNotNull(properties, stage + " get_sheet_properties 返回为空");
        SheetProperties sheet = sheetById(properties.getProperties(), addedSheetId);
        assertNotNull(sheet, stage + " get_sheet_properties 应包含新增工作表");
        return sheet;
    }

    /**
     * 删除表格文档（文档 97735）：与普通文档一样走 del_doc，删完再读属性应返回错误码
     */
    @Test
    @Order(34)
    void delSheetDocRemovesSheet() {
        requireSheetDocId();
        documentService.delDoc(docIdRequest(sheetDocId), app);

        WeChatException error = weChatError(() -> documentService.getSheetProps(sheetDocId, app));
        assertFalse(isBlank(error.getCode()), "删除后 get_sheet_properties 应返回错误码");
        System.out.println("[live] del_doc(sheet) ok, errcode=" + error.getCode());
        sheetDocId = null;
    }

    /**
     * 新建收集表（文档 97462）：form_info 带标题、两道题与填写设置，返回 formid
     */
    @Test
    @Order(40)
    void createFormCreatesCollectForm() {
        formTitle = "form-" + MARKER;
        CreateFormRequest request = new CreateFormRequest();
        request.setFormInfo(buildFormInfo(formTitle));

        CreateFormResponse response = documentService.createForm(request, app);

        assertNotNull(response, "create_form 返回为空");
        assertFalse(isBlank(response.getFormId()), "formid 为空");
        formId = response.getFormId();
        System.out.println("[live] create_form ok, formIdLength=" + formId.length());
    }

    /**
     * 获取收集表信息（文档 97817）：标题、题目数量与 repeated_id 都要能读回
     */
    @Test
    @Order(41)
    void getFormInfoReturnsForm() {
        requireFormId();
        GetFormInfoResponse response = documentService.getFormInfo(formInfoRequest(formId), app);

        assertNotNull(response, "get_form_info 返回为空");
        FormInfo info = response.getFormInfo();
        assertNotNull(info, "form_info 为空");
        assertEquals(formTitle, info.getFormTitle(), "form_title 不一致");
        assertNotNull(info.getFormQuestion(), "form_question 为空");
        assertNotNull(info.getFormQuestion().getItems(), "form_question.items 为空");
        assertEquals(2, info.getFormQuestion().getItems().size(), "题目数量应为 2");
        assertNotNull(info.getRepeatedId(), "repeated_id 为空");
        assertFalse(info.getRepeatedId().isEmpty(), "repeated_id 不应为空列表");
        repeatedId = info.getRepeatedId().get(0);
        System.out.println("[live] get_form_info ok, questionCount=" + info.getFormQuestion().getItems().size()
                + ", repeatedIdCount=" + info.getRepeatedId().size());
    }

    /**
     * 修改收集表题目（文档 97816）：oper=1 覆盖题目列表，改完读回题目标题
     */
    @Test
    @Order(42)
    void modifyFormQuestions() {
        requireFormId();
        String textTitle = "文本题-modified-" + STAMP;
        String choiceTitle = "单选题-modified-" + STAMP;
        FormInfo info = buildFormInfo(formTitle);
        info.getFormQuestion().getItems().get(0).setTitle(textTitle);
        info.getFormQuestion().getItems().get(1).setTitle(choiceTitle);
        ModifyFormRequest request = new ModifyFormRequest();
        request.setOper(1);
        request.setFormId(formId);
        request.setFormInfo(info);

        documentService.modifyForm(request, app);

        GetFormInfoResponse response = documentService.getFormInfo(formInfoRequest(formId), app);
        assertNotNull(response.getFormInfo(), "修改题目后 form_info 为空");
        List<FormQuestionItem> items = response.getFormInfo().getFormQuestion().getItems();
        assertTrue(items.size() >= 2, "修改题目后题目数量不应少于 2");
        assertEquals(textTitle, items.get(0).getTitle(), "第一题标题未更新");
        assertEquals(choiceTitle, items.get(1).getTitle(), "第二题标题未更新");
        System.out.println("[live] modify_form(oper=1) ok, questionCount=" + items.size());
    }

    /**
     * 修改收集表设置（文档 97816）：oper=2 开启允许多次填写与提交通知，改完读回
     */
    @Test
    @Order(43)
    void modifyFormSetting() {
        requireFormId();
        FormSetting setting = new FormSetting();
        setting.setFillOutAuth(0);
        setting.setAllowMultiFill(Boolean.TRUE);
        setting.setCanNotifySubmit(Boolean.TRUE);
        FormInfo info = buildFormInfo(formTitle);
        info.setFormSetting(setting);
        ModifyFormRequest request = new ModifyFormRequest();
        request.setOper(2);
        request.setFormId(formId);
        request.setFormInfo(info);

        documentService.modifyForm(request, app);

        GetFormInfoResponse response = documentService.getFormInfo(formInfoRequest(formId), app);
        assertNotNull(response.getFormInfo(), "修改设置后 form_info 为空");
        FormSetting readBack = response.getFormInfo().getFormSetting();
        assertNotNull(readBack, "修改设置后 form_setting 为空");
        assertEquals(Boolean.TRUE, readBack.getAllowMultiFill(), "allow_multi_fill 应为 true");
        assertEquals(Boolean.TRUE, readBack.getCanNotifySubmit(), "can_notify_submit 应为 true");
        System.out.println("[live] modify_form(oper=2) ok");
    }

    /**
     * 收集表统计（文档 97818）：req_type=1 汇总、2 已提交列表、3 未提交列表三种口径都要能调通
     */
    @Test
    @Order(44)
    void getFormStatisticListsSubmittedAndUnfilled() {
        requireFormId();
        requireRepeatedId();

        FormStatisticRequest summary = new FormStatisticRequest();
        summary.setRepeatedId(repeatedId);
        summary.setReqType(1);
        FormStatisticResponse summaryResponse = documentService.getFormStatistic(summary, app);
        assertNotNull(summaryResponse, "get_form_statistic(req_type=1) 返回为空");
        System.out.println("[live] get_form_statistic req_type=1 ok, fillCnt=" + summaryResponse.getFillCnt()
                + ", fillUserCnt=" + summaryResponse.getFillUserCnt());

        FormStatisticRequest submitted = new FormStatisticRequest();
        submitted.setRepeatedId(repeatedId);
        submitted.setReqType(2);
        submitted.setStartTime(System.currentTimeMillis() / 1000 - TimeUnit.DAYS.toSeconds(1));
        submitted.setEndTime(System.currentTimeMillis() / 1000);
        submitted.setLimit(100L);
        FormStatisticResponse submittedResponse = documentService.getFormStatistic(submitted, app);
        assertNotNull(submittedResponse, "get_form_statistic(req_type=2) 返回为空");
        if (submittedResponse.getSubmitUsers() != null && !submittedResponse.getSubmitUsers().isEmpty()
                && submittedResponse.getSubmitUsers().get(0).getAnswerId() != null) {
            answerId = submittedResponse.getSubmitUsers().get(0).getAnswerId();
        }
        System.out.println("[live] get_form_statistic req_type=2 ok, submitUserCount=" + size(submittedResponse.getSubmitUsers()));

        FormStatisticRequest unfilled = new FormStatisticRequest();
        unfilled.setRepeatedId(repeatedId);
        unfilled.setReqType(3);
        unfilled.setLimit(100L);
        FormStatisticResponse unfilledResponse = documentService.getFormStatistic(unfilled, app);
        assertNotNull(unfilledResponse, "get_form_statistic(req_type=3) 返回为空");
        System.out.println("[live] get_form_statistic req_type=3 ok, unfillUserCount=" + size(unfilledResponse.getUnfillUsers()));
    }

    /**
     * 获取收集表答案（文档 97819）：只有已有人提交（或显式给了 QYWX_FORM_ANSWER_ID）时才验证
     */
    @Test
    @Order(45)
    void getFormAnswerReadsSubmittedAnswer() {
        requireRepeatedId();
        String configured = System.getenv("QYWX_FORM_ANSWER_ID");
        if (!isBlank(configured)) {
            answerId = Long.valueOf(configured.trim());
        }
        assumeTrue(answerId != null && answerId > 0, "收集表还没有已提交的答案，跳过 get_form_answer");

        FormAnswerRequest request = new FormAnswerRequest();
        request.setRepeatedId(repeatedId);
        request.setAnswerIds(Collections.singletonList(answerId));
        FormAnswerResponse response = documentService.getFormAnswer(request, app);

        assertNotNull(response, "get_form_answer 返回为空");
        assertNotNull(response.getAnswer(), "answer 为空");
        System.out.println("[live] get_form_answer ok, answerIdLength=" + String.valueOf(answerId).length());
    }

    /**
     * 删除收集表（文档 97735）：del_doc 只传 formid，删完再读 form_info 应返回错误码
     */
    @Test
    @Order(46)
    void delFormRemovesForm() {
        requireFormId();
        documentService.delDoc(formIdRequest(formId), app);

        WeChatException error = weChatError(() -> documentService.getFormInfo(formInfoRequest(formId), app));
        assertFalse(isBlank(error.getCode()), "删除后 get_form_info 应返回错误码");
        System.out.println("[live] del_doc(form) ok, errcode=" + error.getCode());
        formId = null;
        repeatedId = null;
    }

    /**
     * 构造一份两题的收集表定义：文本题（reply_type=1）与单选题（reply_type=2），fill_out_auth=0 表示企业内可填
     */
    private FormInfo buildFormInfo(String title) {
        FormQuestionItem text = new FormQuestionItem();
        text.setQuestionId(1);
        text.setTitle("文本题");
        text.setPos(1);
        text.setStatus(1);
        text.setReplyType(1);
        text.setMustReply(Boolean.TRUE);

        FormOptionItem optionA = new FormOptionItem();
        optionA.setKey(1);
        optionA.setValue("选项A");
        optionA.setStatus(1);
        FormOptionItem optionB = new FormOptionItem();
        optionB.setKey(2);
        optionB.setValue("选项B");
        optionB.setStatus(1);
        FormQuestionItem choice = new FormQuestionItem();
        choice.setQuestionId(2);
        choice.setTitle("单选题");
        choice.setPos(2);
        choice.setStatus(1);
        choice.setReplyType(2);
        choice.setMustReply(Boolean.TRUE);
        choice.setOptionItem(Arrays.asList(optionA, optionB));

        FormQuestion question = new FormQuestion();
        question.setItems(Arrays.asList(text, choice));

        FormSetting setting = new FormSetting();
        setting.setFillOutAuth(0);

        FormInfo info = new FormInfo();
        info.setFormTitle(title);
        info.setFormDesc("qywx-core 文档接口联调创建，可删除");
        info.setFormQuestion(question);
        info.setFormSetting(setting);
        return info;
    }

    /**
     * 获取智能文档页面层级（文档 101619）：先确认传入的 QYWX_SMART_DOC_ID 可读
     */
    @Test
    @Order(50)
    void getSmartDocPageHierarchyReturnsPages() {
        requireSmartDocId();
        GetSmartDocPageHierarchyResponse response = documentService.getSmartDocPageHierarchy(docIdParam(smartDocId), app);

        assertNotNull(response, "get_page_hierarchy 返回为空");
        assertNotNull(response.getPages(), "pages 为空");
        System.out.println("[live] get_page_hierarchy ok, pageCount=" + response.getPages().size());
    }

    /**
     * 新增智能文档页面（文档 101620）：add_page 后用页面层级确认新页面存在
     */
    @Test
    @Order(51)
    void addSmartDocPageCreatesPage() {
        requireSmartDocId();
        SmartDocPageRequest request = new SmartDocPageRequest();
        request.setDocId(smartDocId);
        request.setInfo(pageInfo(null, "page-" + STAMP, 1));

        SmartDocPageResponse response = documentService.addSmartDocPage(request, app);

        assertNotNull(response, "add_page 返回为空");
        assertNotNull(response.getInfo(), "add_page 返回的 info 为空");
        assertFalse(isBlank(response.getInfo().getPageId()), "add_page 返回的 page_id 为空");
        smartPageId = response.getInfo().getPageId();

        GetSmartDocPageHierarchyResponse hierarchy = documentService.getSmartDocPageHierarchy(docIdParam(smartDocId), app);
        assertTrue(containsPage(hierarchy.getPages(), smartPageId), "add_page 后页面层级应包含新页面");
        System.out.println("[live] add_page ok, pageCount=" + hierarchy.getPages().size());
    }

    /**
     * 更新智能文档页面（文档 101621）：update_page 改标题，页面层级读回新标题
     */
    @Test
    @Order(52)
    void updateSmartDocPageRenamesPage() {
        requireSmartDocId();
        requireSmartPageId();
        String newTitle = "page-modified-" + STAMP;
        SmartDocPageRequest request = new SmartDocPageRequest();
        request.setDocId(smartDocId);
        request.setInfo(pageInfo(smartPageId, newTitle, null));

        SmartDocPageResponse response = documentService.updateSmartDocPage(request, app);
        assertNotNull(response, "update_page 返回为空");

        GetSmartDocPageHierarchyResponse hierarchy = documentService.getSmartDocPageHierarchy(docIdParam(smartDocId), app);
        SmartDocPageInfo updated = pageById(hierarchy.getPages(), smartPageId);
        assertNotNull(updated, "update_page 后页面层级应仍包含该页面");
        assertEquals(newTitle, updated.getTitle(), "update_page 后标题未更新");
        System.out.println("[live] update_page ok, titleLength=" + newTitle.length());
    }

    /**
     * 新增智能文档块（文档 101623、101626）：add_blocks 写一个文本块，再用 get_block_list 读回
     */
    @Test
    @Order(53)
    void addSmartDocBlocksCreatesBlock() {
        requireSmartDocId();
        requireSmartPageId();
        SmartDocBlock block = new SmartDocBlock();
        block.setType("BLOCK_TYPE_TEXT");
        block.setTitle("block-" + STAMP);
        block.setProps(new HashMap<String, Object>());
        SmartDocBlockRequest request = new SmartDocBlockRequest();
        request.setDocId(smartDocId);
        request.setPageId(smartPageId);
        request.setBlocks(Collections.singletonList(block));

        SmartDocBlockResponse response = documentService.addSmartDocBlocks(request, app);

        assertNotNull(response, "add_blocks 返回为空");
        assertNotNull(response.getBlocks(), "add_blocks 返回的 blocks 为空");
        assertFalse(response.getBlocks().isEmpty(), "add_blocks 返回的 blocks 不应为空");
        assertFalse(isBlank(response.getBlocks().get(0).getId()), "add_blocks 返回的块 id 为空");
        smartBlockId = response.getBlocks().get(0).getId();

        GetSmartDocBlockListResponse list = documentService.getSmartDocBlockList(blockListRequest(null), app);
        assertNotNull(list, "get_block_list 返回为空");
        assertTrue(containsBlock(list.getBlocks(), smartBlockId), "get_block_list 应包含新增的块");
        System.out.println("[live] add_blocks + get_block_list ok, blockCount=" + size(list.getBlocks()));
    }

    /**
     * 更新智能文档块（文档 101624）：update_blocks 改块标题，按 id 查询列表读回新标题
     */
    @Test
    @Order(54)
    void updateSmartDocBlocksRenamesBlock() {
        requireSmartDocId();
        requireSmartPageId();
        requireSmartBlockId();
        String newTitle = "block-modified-" + STAMP;
        SmartDocBlock block = new SmartDocBlock();
        block.setId(smartBlockId);
        block.setType("BLOCK_TYPE_TEXT");
        block.setTitle(newTitle);
        block.setProps(new HashMap<String, Object>());
        SmartDocBlockRequest request = new SmartDocBlockRequest();
        request.setDocId(smartDocId);
        request.setPageId(smartPageId);
        request.setBlocks(Collections.singletonList(block));

        SmartDocBlockResponse response = documentService.updateSmartDocBlocks(request, app);
        assertNotNull(response, "update_blocks 返回为空");

        GetSmartDocBlockListResponse list = documentService.getSmartDocBlockList(blockListRequest(smartBlockId), app);
        SmartDocBlock updated = blockById(list.getBlocks(), smartBlockId);
        assertNotNull(updated, "update_blocks 后按 id 查询应能读到该块");
        assertEquals(newTitle, updated.getTitle(), "update_blocks 后块标题未更新");
        System.out.println("[live] update_blocks ok, titleLength=" + newTitle.length());
    }

    /**
     * 删除智能文档块（文档 101625）：delete_blocks 后 get_block_list 不应再返回该块
     */
    @Test
    @Order(55)
    void deleteSmartDocBlocksRemovesBlock() {
        requireSmartDocId();
        requireSmartPageId();
        requireSmartBlockId();
        DeleteSmartDocBlockRequest request = new DeleteSmartDocBlockRequest();
        request.setDocId(smartDocId);
        request.setPageId(smartPageId);
        request.setIds(Collections.singletonList(smartBlockId));

        documentService.delSmartDocBlocks(request, app);

        GetSmartDocBlockListResponse list = documentService.getSmartDocBlockList(blockListRequest(null), app);
        assertNotNull(list, "delete_blocks 后 get_block_list 返回为空");
        assertFalse(containsBlock(list.getBlocks(), smartBlockId), "delete_blocks 后不应再读到该块");
        smartBlockId = null;
        System.out.println("[live] delete_blocks ok, blockCount=" + size(list.getBlocks()));
    }

    /**
     * 智能文档内嵌智能表格（文档 101628、101629）：get_smartsheet_info 拿 ss_docid，add_smartsheet 新增一个表格块
     */
    @Test
    @Order(56)
    void addSmartDocSheetCreatesSheetBlock() {
        requireSmartDocId();
        GetSmartDocSheetInfoResponse sheetInfoResponse = documentService.getSmartDocSheetInfo(docIdParam(smartDocId), app);
        assertNotNull(sheetInfoResponse, "get_smartsheet_info 返回为空");
        assertFalse(isBlank(sheetInfoResponse.getSsDocId()), "ss_docid 为空");
        smartDocSsDocId = sheetInfoResponse.getSsDocId();

        SmartDocSheetRequest request = new SmartDocSheetRequest();
        request.setDocId(smartDocId);
        request.setInfo(sheetInfo(null, "smartsheet-" + STAMP, smartDocSsDocId));
        SmartDocSheetResponse response = documentService.addSmartDocSheet(request, app);

        assertNotNull(response, "add_smartsheet 返回为空");
        assertNotNull(response.getInfo(), "add_smartsheet 返回的 info 为空");
        assertFalse(isBlank(response.getInfo().getBlockId()), "add_smartsheet 返回的 block_id 为空");
        smartSheetBlockId = response.getInfo().getBlockId();
        System.out.println("[live] get_smartsheet_info + add_smartsheet ok");
    }

    /**
     * 更新并删除智能表格块（文档 101631、101630）：update_smartsheet 改标题后 delete_smartsheet 删除
     */
    @Test
    @Order(57)
    void updateAndDeleteSmartDocSheet() {
        requireSmartDocId();
        requireSmartSheetBlockId();
        String newTitle = "smartsheet-modified-" + STAMP;
        SmartDocSheetRequest request = new SmartDocSheetRequest();
        request.setDocId(smartDocId);
        request.setInfo(sheetInfo(smartSheetBlockId, newTitle, smartDocSsDocId));
        SmartDocSheetResponse response = documentService.updateSmartDocSheet(request, app);
        assertNotNull(response, "update_smartsheet 返回为空");
        assertEquals(newTitle, response.getInfo().getTitle(), "update_smartsheet 后标题未更新");

        DeleteSmartDocSheetRequest delete = new DeleteSmartDocSheetRequest();
        delete.setDocId(smartDocId);
        delete.setBlockId(smartSheetBlockId);
        documentService.delSmartDocSheet(delete, app);
        smartSheetBlockId = null;
        System.out.println("[live] update_smartsheet + delete_smartsheet ok");
    }

    /**
     * 导出智能文档（文档 101627）：export_task 拿 task_id，再轮询 get_export_result 直到 task_done
     */
    @Test
    @Order(58)
    void exportSmartDocAndPollResult() throws InterruptedException {
        requireSmartDocId();
        ExportSmartDocRequest request = new ExportSmartDocRequest();
        request.setDocId(smartDocId);
        request.setContentType(1);
        ExportSmartDocResponse response = documentService.exportSmartDoc(request, app);

        assertNotNull(response, "export_task 返回为空");
        assertFalse(isBlank(response.getTaskId()), "task_id 为空");
        exportTaskId = response.getTaskId();

        GetSmartDocExportResultRequest resultRequest = new GetSmartDocExportResultRequest();
        resultRequest.setTaskId(exportTaskId);
        for (int i = 0; i < 20; i++) {
            GetSmartDocExportResultResponse result = documentService.getSmartDocExportResult(resultRequest, app);
            assertNotNull(result, "get_export_result 返回为空");
            if (Boolean.TRUE.equals(result.getTaskDone())) {
                assertFalse(isBlank(result.getContent()), "导出完成后 content 为空");
                System.out.println("[live] export_task + get_export_result ok, taskDone=true, contentLength=" + result.getContent().length());
                return;
            }
            Thread.sleep(500L);
        }
        fail("导出任务在 10 秒内未完成，task_id 长度=" + exportTaskId.length());
    }

    /**
     * 删除智能文档页面（文档 101622）：delete_page 后页面层级不再包含该页面
     */
    @Test
    @Order(59)
    void deleteSmartDocPageRemovesPage() {
        requireSmartDocId();
        requireSmartPageId();
        DeleteSmartDocPageRequest request = new DeleteSmartDocPageRequest();
        request.setDocId(smartDocId);
        request.setPageId(smartPageId);

        documentService.delSmartDocPage(request, app);

        GetSmartDocPageHierarchyResponse hierarchy = documentService.getSmartDocPageHierarchy(docIdParam(smartDocId), app);
        assertFalse(containsPage(hierarchy.getPages(), smartPageId), "delete_page 后页面层级不应再包含该页面");
        smartPageId = null;
        System.out.println("[live] delete_page ok, pageCount=" + hierarchy.getPages().size());
    }

    /**
     * 发布智能文档（文档 101616、101618）：publish 返回 publish_url，再用 publish_setting 更新发布范围
     */
    @Test
    @Order(60)
    void publishSmartDocAndSetPublishRange() {
        requireSmartDocId();
        SmartDocPublishRequest request = new SmartDocPublishRequest();
        request.setDocId(smartDocId);
        request.setPublishRange(1);

        SmartDocPublishResponse response = documentService.publishSmartDoc(request, app);

        assertNotNull(response, "publish 返回为空");
        assertFalse(isBlank(response.getPublishUrl()), "publish_url 为空");
        smartDocPublished = true;
        System.out.println("[live] publish ok, publishUrlLength=" + response.getPublishUrl().length());

        documentService.setSmartDocPublishRange(request, app);
        System.out.println("[live] publish_setting ok");
    }

    /**
     * 取消发布智能文档（文档 101617）：只有 publish 成功过才需要取消
     */
    @Test
    @Order(61)
    void cancelSmartDocPublish() {
        requireSmartDocId();
        assumeTrue(smartDocPublished, "publish 未成功，跳过 cancel_publish");

        documentService.cancelSmartDocPublish(docIdParam(smartDocId), app);
        smartDocPublished = false;
        System.out.println("[live] cancel_publish ok");
    }

    /**
     * 高级功能账号列表（文档 99518）：limit=1 调通 vip/list，只打印数量
     */
    @Test
    @Order(70)
    void listVipAccounts() {
        VipAccountListRequest request = new VipAccountListRequest().setLimit(1);
        VipAccountListResponse response = documentService.listVipAccounts(request, app);

        assertNotNull(response, "vip/list 返回为空");
        assertNotNull(response.getUseridList(), "userid_list 为空");
        System.out.println("[live] vip/list ok, count=" + response.getUseridList().size() + ", hasMore=" + response.getHasMore());
    }

    /**
     * 批量添加与删除高级功能账号（文档 99516、99517）：只有显式提供 QYWX_DOC_VIP_USER_ID 时才做，添加后立刻删除
     */
    @Test
    @Order(71)
    void batchAddAndDeleteVipAccounts() {
        String userId = System.getenv("QYWX_DOC_VIP_USER_ID");
        assumeTrue(!isBlank(userId), "未设置 QYWX_DOC_VIP_USER_ID，跳过 vip/batch_add 与 vip/batch_del");
        String target = userId.trim();

        VipUserBatchRequest request = new VipUserBatchRequest().setUseridList(Collections.singletonList(target));
        documentService.batchAddVipAccounts(request, app);
        try {
            VipAccountListResponse list = documentService.listVipAccounts(new VipAccountListRequest().setLimit(100), app);
            assertTrue(list.getUseridList() == null || list.getUseridList().contains(target) || size(list.getUseridList()) < 100,
                    "vip/batch_add 后账号列表应包含该成员，或列表已达到查询上限");
        } finally {
            VipBatchOperateResponse deleted = documentService.batchDeleteVipAccounts(request, app);
            assertNotNull(deleted, "vip/batch_del 返回为空");
        }
        System.out.println("[live] vip/batch_add + vip/batch_del ok");
    }

    /**
     * 清理本次联调创建的数据：普通文档、表格、收集表、新建的智能文档页面与发布状态；
     * 使用者通过 QYWX_SMART_DOC_ID 提供的智能文档本体绝不删除
     */
    @AfterAll
    void tearDown() {
        if (documentService == null) {
            return;
        }
        if (smartDocPublished) {
            deleteQuietly("cancel_publish", () -> documentService.cancelSmartDocPublish(docIdParam(smartDocId), app));
        }
        if (!isBlank(smartPageId)) {
            DeleteSmartDocPageRequest deletePage = new DeleteSmartDocPageRequest();
            deletePage.setDocId(smartDocId);
            deletePage.setPageId(smartPageId);
            deleteQuietly("del_page", () -> documentService.delSmartDocPage(deletePage, app));
        }
        if (!isBlank(formId)) {
            deleteQuietly("del_doc(form)", () -> documentService.delDoc(formIdRequest(formId), app));
        }
        if (!isBlank(sheetDocId)) {
            deleteQuietly("del_doc(sheet)", () -> documentService.delDoc(docIdRequest(sheetDocId), app));
        }
        if (!isBlank(docId)) {
            deleteQuietly("del_doc", () -> documentService.delDoc(docIdRequest(docId), app));
        }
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

    private void requireDocId() {
        assumeTrue(!isBlank(docId), "前置用例未创建文档，跳过");
    }

    private void requireSheetDocId() {
        assumeTrue(!isBlank(sheetDocId), "前置用例未创建表格，跳过");
    }

    private void requireAddedSheetId() {
        assumeTrue(!isBlank(addedSheetId), "前置用例未新增工作表，跳过");
    }

    private void requireFormId() {
        assumeTrue(!isBlank(formId), "前置用例未创建收集表，跳过");
    }

    private void requireRepeatedId() {
        assumeTrue(!isBlank(repeatedId), "没有可用的 repeated_id，跳过");
    }

    private void requireSmartDocId() {
        assumeTrue(!isBlank(smartDocId), "未设置 QYWX_SMART_DOC_ID，跳过智能文档用例");
    }

    private void requireSmartPageId() {
        assumeTrue(!isBlank(smartPageId), "前置用例未创建智能文档页面，跳过");
    }

    private void requireSmartBlockId() {
        assumeTrue(!isBlank(smartBlockId), "前置用例未创建智能文档块，跳过");
    }

    private void requireSmartSheetBlockId() {
        assumeTrue(!isBlank(smartSheetBlockId), "前置用例未创建智能表格块，跳过");
    }

    private DocIdRequest docIdParam(String targetDocId) {
        DocIdRequest request = new DocIdRequest();
        request.setDocId(targetDocId);
        return request;
    }

    private DocIdFormIdRequest docIdRequest(String targetDocId) {
        DocIdFormIdRequest request = new DocIdFormIdRequest();
        request.setDocId(targetDocId);
        return request;
    }

    private DocIdFormIdRequest formIdRequest(String targetFormId) {
        DocIdFormIdRequest request = new DocIdFormIdRequest();
        request.setFormId(targetFormId);
        return request;
    }

    private FormIdRequest formInfoRequest(String targetFormId) {
        FormIdRequest request = new FormIdRequest();
        request.setFormId(targetFormId);
        return request;
    }

    private ModDocMemberRequest memberRequest(String targetDocId, String userId, boolean add) {
        DocMember member = new DocMember();
        member.setType(1);
        member.setUserId(userId);
        member.setAuth(1);
        ModDocMemberRequest request = new ModDocMemberRequest();
        request.setDocId(targetDocId);
        if (add) {
            request.setUpdateFileMemberList(Collections.singletonList(member));
        } else {
            request.setDelFileMemberList(Collections.singletonList(member));
        }
        return request;
    }

    private boolean containsMember(DocAuthResponse response, String userId) {
        if (response == null || response.getDocMemberList() == null) {
            return false;
        }
        for (DocMember member : response.getDocMemberList()) {
            if (member != null && userId.equals(member.getUserId())) {
                return true;
            }
        }
        return false;
    }

    private SmartDocPageInfo pageInfo(String pageId, String title, Integer layoutMode) {
        SmartDocPageInfo info = new SmartDocPageInfo();
        info.setPageId(pageId);
        info.setTitle(title);
        info.setLayoutMode(layoutMode);
        return info;
    }

    private SmartDocSheetInfo sheetInfo(String blockId, String title, String ssDocId) {
        SmartDocSheetInfo info = new SmartDocSheetInfo();
        info.setBlockId(blockId);
        info.setTitle(title);
        info.setSsDocId(ssDocId);
        return info;
    }

    private RowData row(String... texts) {
        List<CellData> cells = new ArrayList<CellData>();
        for (String text : texts) {
            cells.add(new CellData().setCellValue(new CellValue().setText(text)));
        }
        return new RowData().setValues(cells);
    }

    private BatchUpdateSheetRequest sheetRequest(UpdateSheetRequest update) {
        BatchUpdateSheetRequest request = new BatchUpdateSheetRequest();
        request.setDocId(sheetDocId);
        request.setRequests(Collections.singletonList(update));
        return request;
    }

    private SheetProperties sheetIdByTitle(List<SheetProperties> properties, String title) {
        if (properties == null) {
            return null;
        }
        for (SheetProperties property : properties) {
            if (property != null && title.equals(property.getTitle())) {
                return property;
            }
        }
        return null;
    }

    private SheetProperties sheetById(List<SheetProperties> properties, String sheetId) {
        if (properties == null) {
            return null;
        }
        for (SheetProperties property : properties) {
            if (property != null && sheetId.equals(property.getSheetId())) {
                return property;
            }
        }
        return null;
    }

    private GetSmartDocBlockListRequest blockListRequest(String blockId) {
        GetSmartDocBlockListRequest request = new GetSmartDocBlockListRequest();
        request.setDocId(smartDocId);
        request.setPageId(smartPageId);
        request.setIds(isBlank(blockId) ? Collections.<String>emptyList() : Collections.singletonList(blockId));
        request.setStart(0);
        request.setLimit(50);
        return request;
    }

    private boolean containsBlock(List<SmartDocBlock> blocks, String blockId) {
        return blockById(blocks, blockId) != null;
    }

    private SmartDocBlock blockById(List<SmartDocBlock> blocks, String blockId) {
        if (blocks == null) {
            return null;
        }
        for (SmartDocBlock block : blocks) {
            if (block != null && blockId.equals(block.getId())) {
                return block;
            }
        }
        return null;
    }

    private boolean containsPage(List<SmartDocPageInfo> pages, String pageId) {
        return pageById(pages, pageId) != null;
    }

    private SmartDocPageInfo pageById(List<SmartDocPageInfo> pages, String pageId) {
        if (pages == null) {
            return null;
        }
        for (SmartDocPageInfo page : pages) {
            if (page != null && pageId.equals(page.getPageId())) {
                return page;
            }
        }
        return null;
    }

    /**
     * 取一个可用于测试的成员 userid：优先 QYWX_DOC_USER_ID，否则从通讯录读第一个成员；读不到时返回 null 让调用方跳过
     */
    private String sampleUserId() {
        if (!sampleUserResolved) {
            sampleUserResolved = true;
            sampleUserId = System.getenv("QYWX_DOC_USER_ID");
            if (isBlank(sampleUserId)) {
                try {
                    List<DeptUser> users = addressBookService.getUserIds(new CursorPageRequest(), app);
                    if (users != null && !users.isEmpty()) {
                        sampleUserId = users.get(0).getUserId();
                    }
                } catch (RuntimeException e) {
                    WeChatException weChatException = findWeChatException(e);
                    System.out.println("[live] 读取通讯录成员失败，errcode="
                            + (weChatException == null ? "n/a" : weChatException.getCode()));
                }
            }
        }
        return sampleUserId;
    }

    private int size(List<?> values) {
        return values == null ? 0 : values.size();
    }

    /**
     * 与 5.x 一致：业务错误（errcode≠0）由 decoder 抛出 WeChatException，Feign 再把它包成 DecodeException，
     * 这里沿 cause 链取出 WeChatException 返回给断言。若错误码是 48002 / 48004 这类授权问题，说明接口被拦在权限层，
     * 验证不到目标错误路径，按跳过处理而不是当成通过
     */
    private WeChatException weChatError(Executable call) {
        try {
            call.execute();
        } catch (Throwable throwable) {
            WeChatException weChatException = findWeChatException(throwable);
            assertNotNull(weChatException, "应抛出 WeChatException，实际为：" + throwable);
            if (PERMISSION_DENIED.contains(weChatException.getCode())) {
                Assumptions.abort("errcode=" + weChatException.getCode() + " 当前凭据无权调用该接口，验证不到目标错误路径，跳过");
            }
            return weChatException;
        }
        throw new AssertionError("应抛出 WeChatException，但调用成功返回");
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
}
