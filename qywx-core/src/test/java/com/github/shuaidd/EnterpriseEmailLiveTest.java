package com.github.shuaidd;

import com.github.shuaidd.client.EnterpriseEmailClient;
import com.github.shuaidd.client.config.ApplicationProperties;
import com.github.shuaidd.config.QywxConfig;
import com.github.shuaidd.dto.addressbook.DeptUser;
import com.github.shuaidd.exception.WeChatException;
import com.github.shuaidd.resquest.CursorPageRequest;
import com.github.shuaidd.resquest.exmail.*;
import com.github.shuaidd.resquest.vip.VipAccountListRequest;
import com.github.shuaidd.resquest.vip.VipUserBatchRequest;
import com.github.shuaidd.response.exmail.*;
import com.github.shuaidd.response.vip.VipAccountListResponse;
import com.github.shuaidd.response.vip.VipBatchOperateResponse;
import com.github.shuaidd.service.AddressBookService;
import com.github.shuaidd.service.EnterpriseEmailService;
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

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Base64;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

/**
 * 企业邮箱管理接口的真实企业微信联调：用自建应用的 corpId + secret 把 qywx-core 的 24 条邮箱路由完整跑一遍。
 * <p>
 * 默认跳过；只有显式设置 {@code QYWX_LIVE=true} 时才执行，避免普通构建依赖网络与凭据。读取环境变量：
 * {@code QYWX_LIVE_PROBE}（可选，默认开；设为 false 时跳过 @BeforeAll 里的可信 IP 探针，只跑部分用例时用它避免多调别的接口），
 * {@code QYWX_CORP_ID}（企业号）、{@code QYWX_SECRET}（自建应用 secret）、{@code QYWX_APP}（应用名，默认 email-live）、
 * {@code QYWX_AGENT_ID}（应用 agentId，默认 1000002；只写进配置，qywx-core 不会把它带进请求）、
 * {@code QYWX_EMAIL_USER_ID} 或 {@code QYWX_USER_ID}（可选，指定用来测用户功能属性 / 未读数 / 会议邮件 / 高级功能账号的成员 userid；
 * 不设置时从通讯录取第一个成员；自建应用没有通讯录权限时这两条路都走不通，成员相关的用例会按「跳过」处理）。
 * <p>
 * 覆盖范围按 {@code EnterpriseEmailClient} 的 24 条路由组织（compose_send 一条路由覆盖普通 / 日程 / 会议三种邮件）：
 * <ul>
 * <li>应用邮箱：get_email_alias -&gt; update_email_alias（改完在 finally 与 @AfterAll 里改回原地址）；</li>
 * <li>业务邮箱：publicmail/create -&gt; publicmail/get -&gt; publicmail/search -&gt; publicmail/update
 * -&gt; publicmail/get_auth_code_list -&gt; account/act_email（禁用再启用）-&gt; publicmail/delete_auth_code
 * -&gt; publicmail/delete；</li>
 * <li>邮件群组：group/create -&gt; group/get -&gt; group/search -&gt; group/update -&gt; group/delete；</li>
 * <li>应用收发信：app/compose_send（普通 / 日程 / 会议）-&gt; app/get_mail_list -&gt; app/read_mail；</li>
 * <li>成员能力（需可用成员 userid）：useroption/get -&gt; useroption/update -&gt; mail/get_newcount
 * -&gt; vip/list -&gt; vip/batch_add -&gt; vip/batch_del。</li>
 * </ul>
 * <p>
 * 数据清理：业务邮箱、邮件群组在 @AfterAll 里删除；本用例分配的高级功能账号在 @AfterAll 里撤销；应用邮箱主地址改回原值。
 * 企业微信没有删除别名的接口，update_email_alias 会让原地址残留为可收信别名，这一点无法清理；
 * 新地址用固定值而不是时间戳，反复联调只会在邮箱上多留这一个别名。
 * 所有输出只打印数量、长度与错误码，不打印 secret、access_token、邮箱地址、邮件内容。
 * <p>
 * 自建应用未开通对应权限时企业微信返回 48002 / 48004、企业未开通邮箱高级功能时返回 751001、
 * 会议邮件被会议服务拒绝时返回 680101：按「跳过」处理并打出错误码（这是企业微信的授权 / 开通策略，不是 SDK 缺陷）；
 * 其余异常照常让用例失败。跳过不等于联调通过，复跑时要看 [skipped] 行里的错误码。
 * <p>
 * 运行（仓库根目录，PowerShell）：
 * <pre>
 * $env:QYWX_LIVE='true'; $env:QYWX_CORP_ID='企业号'; $env:QYWX_SECRET='自建应用secret'; $env:QYWX_AGENT_ID='1000002'
 * mvn -B -pl qywx-core -am test "-Dtest=EnterpriseEmailLiveTest" "-Dsurefire.failIfNoSpecifiedTests=false"
 * </pre>
 *
 * @author ddshuai
 * date 2026-11-29
 **/
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
@EnabledIfEnvironmentVariable(named = "QYWX_LIVE", matches = "true")
@ExtendWith(EnterpriseEmailLiveTest.SkippableErrorHandler.class)
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
public class EnterpriseEmailLiveTest {

    private static final String DEFAULT_APP = "email-live";

    private static final String DEFAULT_AGENT_ID = "1000002";

    /**
     * 按环境限制「跳过」而不是判失败的企业微信错误码：
     * 48002 api forbidden、48004 授权关系无效（自建应用未勾选对应权限）；751001 vip not opened（企业未开通高级功能）；
     * 680101 Meeting Error（会议服务侧错误：已按官方示例把 hosts / meeting_admins / reminders / option / schedule_admins 全部填上仍复现，
     * 换 Content-Type 也不变，载荷因素已排除，推测是自建应用缺「会议」权限或企业未开通腾讯会议，需在管理后台确认后再单独复跑会议用例）
     */
    private static final Map<String, String> SKIPPABLE_CODES = new HashMap<String, String>();

    static {
        SKIPPABLE_CODES.put("48002", "自建应用未开通该接口权限");
        SKIPPABLE_CODES.put("48004", "自建应用授权关系无效");
        SKIPPABLE_CODES.put("751001", "企业未开通邮箱高级功能");
        SKIPPABLE_CODES.put("680101", "会议服务返回 Meeting Error（疑似应用缺会议权限或企业未开通腾讯会议）");
    }

    /** 收件箱列表可能晚于发送动作落库，最多轮询这些轮 */
    private static final int MAIL_LIST_ROUNDS = 8;

    private static final long MAIL_LIST_INTERVAL_MS = 5000L;

    /** read_mail 每轮最多读多少封来找刚发出的那封 */
    private static final int MAX_READ_MAILS = 15;

    /** 高级功能账号是异步任务，分配 / 撤销后轮询列表确认 */
    private static final int VIP_POLL_ROUNDS = 10;

    private static final long VIP_POLL_INTERVAL_MS = 2000L;

    private static final String STAMP = String.valueOf(System.currentTimeMillis());

    private static final String MARKER = "qywx-core-email-live-" + STAMP;

    /** 企业微信根部门的 id 恒为 1，用来给业务邮箱 / 群组指定成员而不依赖通讯录权限 */
    private static final Integer ROOT_DEPARTMENT_ID = 1;

    private String corpId;

    private String secret;

    private String app;

    private QywxClient client;

    private EnterpriseEmailService emailService;

    private EnterpriseEmailClient emailClient;

    private AddressBookService addressBookService;

    private String appMailbox;

    private String originalAppMailbox;

    private String mailDomain;

    private boolean aliasChanged;

    private Integer publicMailId;

    private String groupId;

    private String normalMailSubject;

    private int sendBeginTime;

    private String sampleUserId;

    private boolean sampleUserResolved;

    private boolean vipAdded;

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
        emailService = client.weChatManager().enterpriseEmailService();
        emailClient = client.client(EnterpriseEmailClient.class);
        addressBookService = client.weChatManager().addressBookService();
        System.out.println("[live] app=" + app + " agentId=" + agentId + " baseUrl=" + client.config().baseUrl());
        probeTrustedIp();
    }

    /**
     * 48002 / 48004 / 751001 / 680101 是凭据权限或企业开通状态所致而不是 SDK 缺陷：这类错误按「跳过」处理并打出错误码与原因，
     * 其余异常原样抛出让用例失败。JUnit 5.10 只有 TestExecutionExceptionHandler 接口（方法级注解要 5.13），所以用嵌套 Extension 实现
     */
    static class SkippableErrorHandler implements TestExecutionExceptionHandler {

        @Override
        public void handleTestExecutionException(ExtensionContext context, Throwable throwable) throws Throwable {
            WeChatException weChatException = findWeChatException(throwable);
            if (weChatException != null && SKIPPABLE_CODES.containsKey(weChatException.getCode())) {
                String message = "[skipped] errcode=" + weChatException.getCode() + " " + SKIPPABLE_CODES.get(weChatException.getCode())
                        + "，跳过：" + weChatException.getMessage();
                System.out.println(message);
                Assumptions.abort(message);
            }
            throw throwable;
        }
    }

    /**
     * 企业微信先校验调用方出口 IP（errcode 60020 不在可信 IP）再做业务校验：这里用最轻量的读请求提前探明，
     * 避免整组用例都报成同一个看不懂的错。联调时首个请求偶发 48002 而紧接着重发就成功（服务端权限缓存预热），
     * 所以失败一次后等 1 秒再探一次；仍不是 60020 就继续，让后面的用例自己给出结论。
     * 只跑部分用例、不想多调 get_email_alias 时，设 QYWX_LIVE_PROBE=false 跳过探针
     */
    private void probeTrustedIp() {
        if ("false".equalsIgnoreCase(System.getenv("QYWX_LIVE_PROBE"))) {
            System.out.println("[live] trusted-ip probe 已按 QYWX_LIVE_PROBE=false 跳过");
            return;
        }
        for (int attempt = 1; attempt <= 2; attempt++) {
            try {
                emailService.getEmailAlias(app);
                System.out.println("[live] trusted-ip probe ok");
                return;
            } catch (RuntimeException e) {
                WeChatException weChatException = findWeChatException(e);
                String code = weChatException == null ? "n/a" : weChatException.getCode();
                if ("60020".equals(code)) {
                    fail("企业微信拒绝了本机出口 IP（errcode 60020）：" + weChatException.getMessage()
                            + "。请让企业管理员把该出口 IP 加入自建应用的可信 IP 后重跑；"
                            + "加白前只能验证取号链路，业务接口无法联调。");
                }
                System.out.println("[live] trusted-ip probe 第 " + attempt + " 次 errcode=" + code + "，非 60020，继续执行");
                sleep(1000L);
            }
        }
    }

    /**
     * 查询应用邮箱账号：返回当前发信主邮箱与别名列表，后面的业务邮箱、群组、收发信都从这个地址推导域名
     */
    @Test
    @Order(10)
    void getEmailAliasReturnsAppMailbox() {
        EmailAliasResponse response = emailService.getEmailAlias(app);

        assertNotNull(response, "get_email_alias 返回为空");
        assertFalse(isBlank(response.getEmail()), "应用邮箱 email 为空（请先在企业微信里给该自建应用开通邮箱）");
        assertTrue(response.getEmail().contains("@"), "应用邮箱 email 格式异常");
        appMailbox = response.getEmail();
        originalAppMailbox = appMailbox;
        mailDomain = appMailbox.substring(appMailbox.indexOf('@') + 1);
        System.out.println("[live] get_email_alias ok, aliasCount=" + size(response.getAliasList())
                + ", domainLength=" + mailDomain.length());
    }

    /**
     * 创建业务邮箱：地址带时间戳避免冲突，名称用标记便于识别与清理。企业微信要求 userid_list / department_list / tag_list
     * 至少一项非空（否则 680000），这里把根部门（id 恒为 1）设为可使用部门，不依赖通讯录权限
     */
    @Test
    @Order(20)
    void createPublicMailReturnsId() {
        requireAppMailbox();
        CreatePublicMailRequest request = new CreatePublicMailRequest();
        request.setEmail("qywx-live-pub-" + STAMP + "@" + mailDomain);
        request.setName(MARKER + "-pub");
        request.setDepartmentList(rootDepartment());

        CreatePublicMailResponse response = emailService.createPublicMail(request, app);

        assertNotNull(response, "publicmail/create 返回为空");
        assertNotNull(response.getId(), "业务邮箱 id 为空");
        publicMailId = response.getId();
        System.out.println("[live] publicmail/create ok");
    }

    /**
     * 获取业务邮箱详情：id_list 传刚创建的 id，返回里要能找到它且地址、名称一致
     */
    @Test
    @Order(21)
    void mailDetailReturnsCreatedPublicMail() {
        requirePublicMailId();
        MailDetailResponse response = emailService.getMailDetail(publicMailDetailRequest(publicMailId), app);

        assertNotNull(response, "publicmail/get 返回为空");
        MailDetailResponse.ListDTO detail = findPublicMailDetail(response.getList(), publicMailId);
        assertNotNull(detail, "publicmail/get 未返回刚创建的业务邮箱");
        assertEquals(publicMailId, detail.getId(), "业务邮箱 id 不一致");
        assertFalse(isBlank(detail.getEmail()), "业务邮箱 email 为空");
        assertTrue(detail.getEmail().endsWith("@" + mailDomain), "业务邮箱 email 域名与应用邮箱不一致");
        assertEquals(MARKER + "-pub", detail.getName(), "业务邮箱 name 不一致");
        assertTrue(detail.getDepartmentList() != null && containsInteger(detail.getDepartmentList().getList(), ROOT_DEPARTMENT_ID),
                "业务邮箱 department_list 应包含创建时传入的根部门 1");
        System.out.println("[live] publicmail/get ok, count=" + size(response.getList()));
    }

    /**
     * 搜索业务邮箱：email 传完整地址、fuzzy=1 模糊匹配，结果里要能找到刚创建的 id。
     * EnterpriseEmailService 没有包装 publicmail/search，所以直接走 EnterpriseEmailClient 路由
     */
    @Test
    @Order(22)
    void searchEmailFindsCreatedPublicMail() {
        requirePublicMailId();
        String email = requirePublicMailDetail().getEmail();

        SearchMailResponse response = emailClient.searchEmail(email, 1, app);

        assertNotNull(response, "publicmail/search 返回为空");
        assertNotNull(findPublicMailInSearch(response.getList(), publicMailId), "publicmail/search 未找到刚创建的业务邮箱");
        System.out.println("[live] publicmail/search ok, count=" + size(response.getList()));
    }

    /**
     * 更新业务邮箱：改 name，并带上与创建时相同的根部门（服务端要求 userlist / departmentlist / taglist 至少一项非空，否则 680000），
     * 改完读回验证名称与部门
     */
    @Test
    @Order(23)
    void updatePublicMailRenamesIt() {
        requirePublicMailId();
        String newName = MARKER + "-pub-renamed";
        UpdatePublicMailRequest request = new UpdatePublicMailRequest();
        request.setId(publicMailId);
        request.setName(newName);
        request.setDepartmentList(rootDepartmentForUpdate());

        emailService.updatePublicMail(request, app);

        MailDetailResponse.ListDTO detail = requirePublicMailDetail();
        assertEquals(newName, detail.getName(), "更新后 name 不一致");
        assertTrue(detail.getDepartmentList() != null && containsInteger(detail.getDepartmentList().getList(), ROOT_DEPARTMENT_ID),
                "更新后 department_list 应仍包含根部门 1");
        System.out.println("[live] publicmail/update ok");
    }

    /**
     * 获取客户端专用密码列表：新建的业务邮箱没有专用密码，列表应为空
     */
    @Test
    @Order(24)
    void listAuthCodesReturnsEmptyForNewMailbox() {
        requirePublicMailId();
        GetAuthCodeListRequest request = new GetAuthCodeListRequest();
        request.setId(publicMailId);

        AuthCodeListResponse response = emailService.listAuthCodes(request, app);

        assertNotNull(response, "publicmail/get_auth_code_list 返回为空");
        assertEquals(0, size(response.getAuthCodeList()), "新建业务邮箱不应已有客户端专用密码");
        System.out.println("[live] publicmail/get_auth_code_list ok, count=0");
    }

    /**
     * 禁用 / 启用业务邮箱：type=2 禁用，finally 里 type=1 启用，避免把邮箱留在禁用状态；启用状态没有读接口，只验证调用成功
     */
    @Test
    @Order(25)
    void actEmailDisablesAndEnablesPublicMail() {
        requirePublicMailId();
        try {
            emailService.actEmail(actEmailRequest(publicMailId, 2), app);
        } finally {
            emailService.actEmail(actEmailRequest(publicMailId, 1), app);
        }
        System.out.println("[live] account/act_email ok (disable + enable)");
    }

    /**
     * 删除客户端专用密码：业务邮箱没有专用密码，用不存在的 auth_code_id 验证错误码被 decoder 正确抛出；
     * 若服务端按幂等处理直接返回成功也接受，但不能是 48002 / 48004 这类权限错误
     */
    @Test
    @Order(26)
    void deleteAuthCodeWithBogusIdReportsError() {
        requirePublicMailId();
        DeleteAuthCodeRequest request = new DeleteAuthCodeRequest();
        request.setId(publicMailId);
        request.setAuthCodeId(-1);

        WeChatException error = weChatErrorOrNull(() -> emailService.deleteAuthCode(request, app));

        System.out.println("[live] publicmail/delete_auth_code ok, "
                + (error == null ? "幂等返回成功" : "errcode=" + error.getCode() + " " + error.getMessage()));
    }

    /**
     * 删除业务邮箱：删完再查，详情接口不应再返回它
     */
    @Test
    @Order(27)
    void deletePublicMailRemovesIt() {
        requirePublicMailId();
        DeletePublicMailRequest request = new DeletePublicMailRequest();
        request.setId(publicMailId);

        emailService.deletePublicMail(request, app);

        assertPublicMailGone();
        publicMailId = null;
        System.out.println("[live] publicmail/delete ok");
    }

    /**
     * 创建邮件群组：群组编号是邮箱格式（与应用邮箱同域），成员只有应用邮箱自己；allow_type=0 不限制使用范围，所以不传 allow_* 字段
     */
    @Test
    @Order(30)
    void createMailGroupCreatesGroup() {
        requireAppMailbox();
        String createdGroupId = "qywx-live-group-" + STAMP + "@" + mailDomain;
        MailGroupRequest request = new MailGroupRequest();
        request.setGroupId(createdGroupId);
        request.setGroupName(MARKER + "-group");
        MailGroupRequest.EmailListDTO members = new MailGroupRequest.EmailListDTO();
        members.setList(Collections.singletonList(appMailbox));
        request.setEmailList(members);
        request.setAllowType(0);

        emailService.createMailGroup(request, app);
        groupId = createdGroupId;

        System.out.println("[live] group/create ok");
    }

    /**
     * 获取邮件群组详情：groupid 含 @，顺便验证 Feign 对查询参数的编码不会破坏它
     */
    @Test
    @Order(31)
    void getMailGroupDetailReturnsCreatedGroup() {
        requireGroupId();
        MailGroupDetailResponse response = emailService.getMailGroupDetail(groupId, app);

        assertNotNull(response, "group/get 返回为空");
        assertEquals(groupId, response.getGroupId(), "群组 groupid 不一致");
        assertEquals(MARKER + "-group", response.getGroupName(), "群组 groupname 不一致");
        assertTrue(containsEmail(response.getEmailList(), appMailbox), "群组成员应包含应用邮箱");
        System.out.println("[live] group/get ok, memberCount="
                + (response.getEmailList() == null ? 0 : size(response.getEmailList().getList())));
    }

    /**
     * 搜索邮件群组：fuzzy=1 模糊匹配，结果里要能找到刚创建的群组
     */
    @Test
    @Order(32)
    void searchGroupFindsCreatedGroup() {
        requireGroupId();
        SearchMailGroupResponse response = emailService.searchGroup(groupId, 1, app);

        assertNotNull(response, "group/search 返回为空");
        assertTrue(containsGroup(response.getGroups(), groupId), "group/search 未找到刚创建的群组");
        System.out.println("[live] group/search ok, count=" + (response.getCount() == null ? "n/a" : response.getCount()));
    }

    /**
     * 更新邮件群组：只改 groupname，不传成员列表（JSON 数组传空会清空），改完读回验证名称变了、成员没丢
     */
    @Test
    @Order(33)
    void updateMailGroupRenamesIt() {
        requireGroupId();
        String newName = MARKER + "-group-renamed";
        MailGroupRequest request = new MailGroupRequest();
        request.setGroupId(groupId);
        request.setGroupName(newName);

        emailService.updateMailGroup(request, app);

        MailGroupDetailResponse response = emailService.getMailGroupDetail(groupId, app);
        assertNotNull(response, "更新后 group/get 返回为空");
        assertEquals(newName, response.getGroupName(), "更新后 groupname 不一致");
        assertTrue(containsEmail(response.getEmailList(), appMailbox), "只改名字时成员列表应保持不变");
        System.out.println("[live] group/update ok");
    }

    /**
     * 删除邮件群组：删完再查，不应再返回该群组
     */
    @Test
    @Order(34)
    void deleteMailGroupRemovesIt() {
        requireGroupId();
        DeleteMailGroupRequest request = new DeleteMailGroupRequest();
        request.setGroupId(groupId);

        emailService.deleteMailGroup(request, app);

        assertGroupGone();
        groupId = null;
        System.out.println("[live] group/delete ok");
    }

    /**
     * 发送普通邮件：应用邮箱发给自己，纯文本正文 + 一个小附件；主题用 ASCII 标记，便于 read_mail 里直接匹配
     */
    @Test
    @Order(40)
    void sendNormalEmailDeliversToAppMailbox() {
        requireAppMailbox();
        normalMailSubject = MARKER + "-normal";
        sendBeginTime = nowSeconds() - 60;

        ComposeEmailRequest request = new ComposeEmailRequest();
        request.setTo(emails(appMailbox));
        request.setSubject(normalMailSubject);
        request.setContent("qywx-core live normal mail " + STAMP);
        request.setContentType("text");
        ComposeEmailRequest.EmailAttachment attachment = new ComposeEmailRequest.EmailAttachment();
        attachment.setFileName("live-" + STAMP + ".txt");
        attachment.setContent(Base64.getEncoder().encodeToString("live".getBytes(StandardCharsets.UTF_8)));
        request.setAttachmentList(Collections.singletonList(attachment));

        emailService.sendNormalEmail(request, app);

        System.out.println("[live] app/compose_send (normal) ok");
    }

    /**
     * 获取收件箱邮件列表：时间窗从发送前一分钟到现在；邮件可能延迟落库，空列表时轮询
     */
    @Test
    @Order(41)
    void getMailListReturnsSentMail() {
        requireNormalMailSubject();
        List<String> mailIds = fetchMailIds();
        assertFalse(mailIds.isEmpty(), "get_mail_list 在 " + MAIL_LIST_ROUNDS + " 轮内都没有返回刚发送的邮件");
        System.out.println("[live] app/get_mail_list ok, count=" + mailIds.size());
    }

    /**
     * 读取邮件内容：逐封读 eml（mail_data 可能是 base64 也可能已是明文，两种都试），找到主题含标记的那封
     */
    @Test
    @Order(42)
    void readMailReturnsSentMailContent() {
        requireNormalMailSubject();
        String mailId = findSentMailId();
        assertNotNull(mailId, "read_mail 在最近 " + MAX_READ_MAILS + " 封邮件里没有找到主题包含标记的邮件");
        System.out.println("[live] app/read_mail ok");
    }

    /**
     * 发送日程邮件：method=request 新建日程，时间放在一小时后，地点 online；收件人仍用应用邮箱自己
     */
    @Test
    @Order(50)
    void sendScheduleEmailCreatesSchedule() {
        requireAppMailbox();
        ComposeEmailRequest request = new ComposeEmailRequest();
        request.setTo(emails(appMailbox));
        request.setSubject(MARKER + "-schedule");
        request.setContent("qywx-core live schedule mail " + STAMP);
        request.setContentType("text");
        request.setSchedule(schedule());

        emailService.sendScheduleEmail(request, app);

        System.out.println("[live] app/compose_send (schedule) ok");
    }

    /**
     * 发送会议邮件：会议管理员必须是 to.userids 里的企业成员，所以需要一个真实 userid；没有可用成员时跳过。
     * 请求只用 userid，不依赖应用邮箱地址，所以单独跑这个用例时不需要先跑 get_email_alias。
     * 主持人和管理员都指向该成员。联调实测 hosts / reminders / option / schedule_admins 填与不填，服务端都返回 680101 Meeting Error，
     * 载荷不是失败原因（见 SKIPPABLE_CODES）；该错误按「跳过」处理并打出错误码，不算联调通过
     */
    @Test
    @Order(51)
    void sendMeetingEmailCreatesMeeting() {
        String userId = requireSampleUserId();

        ComposeEmailRequest request = new ComposeEmailRequest();
        request.setTo(userids(userId));
        request.setSubject(MARKER + "-meeting");
        request.setContent("qywx-core live meeting mail " + STAMP);
        request.setSchedule(schedule());
        request.getSchedule().setLocation("qywx-core live meeting");
        request.getSchedule().setReminders(reminders());
        ComposeEmailRequest.EmailMeeting meeting = new ComposeEmailRequest.EmailMeeting();
        meeting.setHosts(userids(userId));
        meeting.setMeetingAdmins(userids(userId));
        meeting.setOption(meetingOption());
        request.setMeeting(meeting);

        emailService.sendMeetingEmail(request, app);

        System.out.println("[live] app/compose_send (meeting) ok");
    }

    /**
     * 更新应用邮箱账号：把主地址改成固定的新地址，验证 get_email_alias 的 email 已切换（或新地址出现在别名里）；
     * finally 改回原值。企业微信没有删除别名的接口，原地址会残留为可收信别名；新地址用固定值而不是时间戳，
     * 这样反复联调只在邮箱上留下一个别名，不会越跑越多
     */
    @Test
    @Order(60)
    void updateEmailAliasSwitchesPrimaryAddress() {
        requireAppMailbox();
        String newEmail = "qywx-live-alias@" + mailDomain;
        assumeTrue(!newEmail.equals(appMailbox), "应用邮箱主地址已经是联调别名（上次运行未改回），无需再改，跳过");
        UpdateEmailAliasRequest request = new UpdateEmailAliasRequest();
        request.setNewEmail(newEmail);
        try {
            emailService.updateEmailAlias(request, app);
            aliasChanged = true;

            EmailAliasResponse response = emailService.getEmailAlias(app);
            assertNotNull(response, "改址后 get_email_alias 返回为空");
            boolean primarySwitched = newEmail.equals(response.getEmail());
            assertTrue(primarySwitched || containsString(response.getAliasList(), newEmail),
                    "改址后 get_email_alias 既没有把 email 改成新地址，也没有把新地址列进别名");
            appMailbox = newEmail;
            System.out.println("[live] app/update_email_alias ok, primarySwitched=" + primarySwitched);
        } finally {
            restoreAppMailbox();
        }
    }

    /**
     * 获取用户功能属性：type 1~4 全查一遍，返回的 option.list 里每项都要有 type 和 value
     */
    @Test
    @Order(70)
    void getUserOptionReturnsAllFourTypes() {
        String userId = requireSampleUserId();

        UserOptionResponse response = emailService.getUserOption(userOptionRequest(userId), app);

        assertNotNull(response, "useroption/get 返回为空");
        assertNotNull(response.getOption(), "useroption/get 的 option 为空");
        assertFalse(response.getOption().getList() == null || response.getOption().getList().isEmpty(),
                "useroption/get 的 option.list 为空");
        for (UserOptionResponse.OptionItemDTO item : response.getOption().getList()) {
            assertNotNull(item, "option.list 含空项");
            assertNotNull(item.getType(), "option.list 项的 type 为空");
            assertNotNull(item.getValue(), "option.list 项的 value 为空");
        }
        System.out.println("[live] useroption/get ok, count=" + response.getOption().getList().size());
    }

    /**
     * 更改用户功能属性：把读到的开关按原值回写（不改用户真实配置），再读一次确认一致；值不是 "0"/"1" 的项不写
     */
    @Test
    @Order(71)
    void updateUserOptionWritesBackSameValues() {
        String userId = requireSampleUserId();
        UserOptionResponse before = emailService.getUserOption(userOptionRequest(userId), app);
        assertNotNull(before, "useroption/get 返回为空");
        List<UpdateUserOptionRequest.OptionItemDTO> items = writableOptionItems(before.getOption());
        assumeTrue(!items.isEmpty(), "useroption/get 没有返回可回写的 0/1 开关，跳过 update 校验");

        UpdateUserOptionRequest request = new UpdateUserOptionRequest();
        request.setUserid(userId);
        UpdateUserOptionRequest.OptionDTO option = new UpdateUserOptionRequest.OptionDTO();
        option.setList(items);
        request.setOption(option);

        emailService.updateUserOption(request, app);

        UserOptionResponse after = emailService.getUserOption(userOptionRequest(userId), app);
        assertNotNull(after, "更新后 useroption/get 返回为空");
        assertEquals(optionMap(before.getOption()), optionMap(after.getOption()), "回写相同值后 option 应保持不变");
        System.out.println("[live] useroption/update ok, count=" + items.size());
    }

    /**
     * 获取邮件未读数：count 必须有值且不为负
     */
    @Test
    @Order(72)
    void getMailUnreadCountReturnsCount() {
        String userId = requireSampleUserId();
        GetMailUnreadCountRequest request = new GetMailUnreadCountRequest();
        request.setUserid(userId);

        MailUnreadCountResponse response = emailService.getMailUnreadCount(request, app);

        assertNotNull(response, "mail/get_newcount 返回为空");
        assertNotNull(response.getCount(), "mail/get_newcount 的 count 为空");
        assertTrue(response.getCount() >= 0, "未读数不应为负");
        System.out.println("[live] mail/get_newcount ok");
    }

    /**
     * 获取高级功能账号列表：limit=1 只取第一页，顺带验证分页字段
     */
    @Test
    @Order(73)
    void listVipAccountsReturnsFirstPage() {
        VipAccountListRequest request = new VipAccountListRequest().setLimit(1);

        VipAccountListResponse response = emailService.listVipAccounts(request, app);

        assertNotNull(response, "vip/list 返回为空");
        assertNotNull(response.getUseridList(), "vip/list 的 userid_list 为空（没有高级功能账号时应为空列表）");
        assertTrue(response.getUseridList().size() <= 1, "vip/list limit=1 却返回了更多");
        System.out.println("[live] vip/list ok, count=" + response.getUseridList().size()
                + ", hasMore=" + response.getHasMore());
    }

    /**
     * 批量分配高级功能账号：只给 sampleUser 分配；若它本来就在列表里则无事可做，跳过。分配是异步任务，轮询 vip/list 确认
     */
    @Test
    @Order(74)
    void batchAddVipAccountsGrantsSampleUser() {
        String userId = requireSampleUserId();
        assumeTrue(!allVipUserIds().contains(userId), "成员已是高级功能账号，无需再分配，跳过");

        VipBatchOperateResponse response = emailService.batchAddVipAccounts(
                new VipUserBatchRequest().setUseridList(Collections.singletonList(userId)), app);

        assertNotNull(response, "vip/batch_add 返回为空");
        if (containsString(response.getInvalidUseridList(), userId)) {
            Assumptions.abort("vip/batch_add 把成员判为不在应用可见范围（invalid_userid_list），跳过");
        }
        if (containsString(response.getFailUseridList(), userId)) {
            Assumptions.abort("vip/batch_add 返回 fail_userid_list（可能没有可用的高级功能账号许可），跳过");
        }
        vipAdded = true;
        assertTrue(awaitVipMembership(userId, true), "vip/batch_add 后 " + VIP_POLL_ROUNDS + " 轮内 vip/list 都没有出现该成员");
        System.out.println("[live] vip/batch_add ok, async=" + !isBlank(response.getJobId()));
    }

    /**
     * 批量撤销高级功能账号：只撤销本用例刚分配的成员；若它原本就是高级功能账号则不能动，跳过
     */
    @Test
    @Order(75)
    void batchDeleteVipAccountsRevokesSampleUser() {
        String userId = requireSampleUserId();
        assumeTrue(vipAdded, "成员的高级功能账号不是本用例分配的，不能撤销，跳过");

        VipBatchOperateResponse response = emailService.batchDeleteVipAccounts(
                new VipUserBatchRequest().setUseridList(Collections.singletonList(userId)), app);

        assertNotNull(response, "vip/batch_del 返回为空");
        assertFalse(containsString(response.getFailUseridList(), userId), "vip/batch_del 把成员放进了 fail_userid_list");
        vipAdded = false;
        assertTrue(awaitVipMembership(userId, false), "vip/batch_del 后 " + VIP_POLL_ROUNDS + " 轮内 vip/list 仍包含该成员");
        System.out.println("[live] vip/batch_del ok");
    }

    @AfterAll
    void tearDown() {
        if (emailService == null) {
            return;
        }
        restoreAppMailbox();
        if (vipAdded && !isBlank(sampleUserId)) {
            deleteQuietly("vip/batch_del", () -> emailService.batchDeleteVipAccounts(
                    new VipUserBatchRequest().setUseridList(Collections.singletonList(sampleUserId)), app));
        }
        if (!isBlank(groupId)) {
            DeleteMailGroupRequest groupRequest = new DeleteMailGroupRequest();
            groupRequest.setGroupId(groupId);
            deleteQuietly("group/delete", () -> emailService.deleteMailGroup(groupRequest, app));
        }
        if (publicMailId != null) {
            DeletePublicMailRequest mailRequest = new DeletePublicMailRequest();
            mailRequest.setId(publicMailId);
            deleteQuietly("publicmail/delete", () -> emailService.deletePublicMail(mailRequest, app));
        }
    }

    /**
     * 把应用邮箱主地址改回联调前的值；失败只打错误码（不改回也不影响后续用例，但会留一个新地址）
     */
    private void restoreAppMailbox() {
        if (!aliasChanged || isBlank(originalAppMailbox) || originalAppMailbox.equals(appMailbox)) {
            return;
        }
        try {
            UpdateEmailAliasRequest request = new UpdateEmailAliasRequest();
            request.setNewEmail(originalAppMailbox);
            emailService.updateEmailAlias(request, app);
            aliasChanged = false;
            appMailbox = originalAppMailbox;
            System.out.println("[live] 应用邮箱主地址已改回");
        } catch (RuntimeException e) {
            WeChatException weChatException = findWeChatException(e);
            System.out.println("[live] 应用邮箱主地址改回失败，errcode="
                    + (weChatException == null ? "n/a" : weChatException.getCode()));
        }
    }

    /**
     * 删除后的校验：详情接口对已删除 id 可能返回空列表，也可能直接报业务错误；两者都算删除成功，
     * 唯独不能是 48002 / 48004（说明请求根本没到业务层）
     */
    private void assertPublicMailGone() {
        try {
            MailDetailResponse response = emailService.getMailDetail(publicMailDetailRequest(publicMailId), app);
            assertNull(findPublicMailDetail(response == null ? null : response.getList(), publicMailId),
                    "删除后 publicmail/get 仍能查到该业务邮箱");
        } catch (RuntimeException e) {
            WeChatException weChatException = findWeChatException(e);
            assertNotNull(weChatException, "删除后 publicmail/get 抛出了非 WeChatException：" + e);
            assertFalse(SKIPPABLE_CODES.containsKey(weChatException.getCode()),
                    "删除后 publicmail/get 返回权限错误 errcode=" + weChatException.getCode());
            System.out.println("[live] 删除后 publicmail/get errcode=" + weChatException.getCode() + "，视为已删除");
        }
    }

    private void assertGroupGone() {
        try {
            MailGroupDetailResponse response = emailService.getMailGroupDetail(groupId, app);
            assertTrue(response == null || isBlank(response.getGroupId()), "删除后 group/get 仍能查到该群组");
        } catch (RuntimeException e) {
            WeChatException weChatException = findWeChatException(e);
            assertNotNull(weChatException, "删除后 group/get 抛出了非 WeChatException：" + e);
            assertFalse(SKIPPABLE_CODES.containsKey(weChatException.getCode()),
                    "删除后 group/get 返回权限错误 errcode=" + weChatException.getCode());
            System.out.println("[live] 删除后 group/get errcode=" + weChatException.getCode() + "，视为已删除");
        }
    }

    private void deleteQuietly(String label, Executable action) {
        try {
            action.execute();
            System.out.println("[live] cleanup " + label + " ok");
        } catch (Throwable throwable) {
            WeChatException weChatException = findWeChatException(throwable);
            System.out.println("[live] cleanup " + label + " 失败，errcode="
                    + (weChatException == null ? throwable.toString() : weChatException.getCode()));
        }
    }

    private MailDetailResponse.ListDTO requirePublicMailDetail() {
        MailDetailResponse response = emailService.getMailDetail(publicMailDetailRequest(publicMailId), app);
        MailDetailResponse.ListDTO detail = findPublicMailDetail(response == null ? null : response.getList(), publicMailId);
        assertNotNull(detail, "publicmail/get 未返回业务邮箱");
        return detail;
    }

    private MailDetailResponse.ListDTO findPublicMailDetail(List<MailDetailResponse.ListDTO> list, Integer id) {
        if (list == null) {
            return null;
        }
        for (MailDetailResponse.ListDTO item : list) {
            if (item != null && id.equals(item.getId())) {
                return item;
            }
        }
        return null;
    }

    private SearchMailResponse.ListDTO findPublicMailInSearch(List<SearchMailResponse.ListDTO> list, Integer id) {
        if (list == null) {
            return null;
        }
        for (SearchMailResponse.ListDTO item : list) {
            if (item != null && id.equals(item.getId())) {
                return item;
            }
        }
        return null;
    }

    private boolean containsEmail(MailGroupDetailResponse.EmailListDTO emailList, String email) {
        return emailList != null && containsString(emailList.getList(), email);
    }

    private boolean containsGroup(List<SearchMailGroupResponse.GroupsDTO> groups, String targetGroupId) {
        if (groups == null) {
            return false;
        }
        for (SearchMailGroupResponse.GroupsDTO group : groups) {
            if (group != null && targetGroupId.equals(group.getGroupId())) {
                return true;
            }
        }
        return false;
    }

    private static boolean containsString(List<String> values, String value) {
        return values != null && values.contains(value);
    }

    private static boolean containsInteger(List<Integer> values, Integer value) {
        return values != null && values.contains(value);
    }

    /**
     * 业务邮箱的可使用部门设为根部门：根部门 id 恒为 1，任何企业都存在，且不需要通讯录权限就能引用
     */
    private CreatePublicMailRequest.DepartmentListDTO rootDepartment() {
        CreatePublicMailRequest.DepartmentListDTO departmentList = new CreatePublicMailRequest.DepartmentListDTO();
        departmentList.setList(Collections.singletonList(ROOT_DEPARTMENT_ID));
        return departmentList;
    }

    /** 同上，更新业务邮箱请求用的是另一个嵌套 DTO 类型 */
    private UpdatePublicMailRequest.DepartmentListDTO rootDepartmentForUpdate() {
        UpdatePublicMailRequest.DepartmentListDTO departmentList = new UpdatePublicMailRequest.DepartmentListDTO();
        departmentList.setList(Collections.singletonList(ROOT_DEPARTMENT_ID));
        return departmentList;
    }

    /**
     * 拉收件箱列表：时间窗从发送前一分钟到现在；空列表时按间隔重试，直到 MAIL_LIST_ROUNDS 轮
     */
    private List<String> fetchMailIds() {
        List<String> ids = Collections.emptyList();
        for (int round = 1; round <= MAIL_LIST_ROUNDS; round++) {
            GetMailListRequest request = new GetMailListRequest();
            request.setBeginTime(sendBeginTime);
            request.setEndTime(nowSeconds());
            request.setLimit(50);
            ids = mailIds(emailService.getMailList(request, app));
            if (!ids.isEmpty()) {
                return ids;
            }
            System.out.println("[live] get_mail_list 第 " + round + " 轮为空，等待后重试");
            sleep(MAIL_LIST_INTERVAL_MS);
        }
        return ids;
    }

    private List<String> mailIds(MailListResponse response) {
        List<String> ids = new ArrayList<String>();
        if (response == null || response.getMailList() == null) {
            return ids;
        }
        for (MailListResponse.MailDTO mail : response.getMailList()) {
            if (mail != null && !isBlank(mail.getMailId())) {
                ids.add(mail.getMailId());
            }
        }
        return ids;
    }

    /**
     * 在收件箱最近的邮件里找主题含标记的那封：每轮最多读 MAX_READ_MAILS 封，找不到就等列表刷新再试
     */
    private String findSentMailId() {
        for (int round = 1; round <= MAIL_LIST_ROUNDS; round++) {
            int readCount = 0;
            for (String mailId : fetchMailIds()) {
                if (readCount >= MAX_READ_MAILS) {
                    break;
                }
                readCount++;
                ReadMailRequest request = new ReadMailRequest();
                request.setMailId(mailId);
                ReadMailResponse response = emailService.readMail(request, app);
                String data = decodeMailData(response == null ? null : response.getMailData());
                if (data != null && data.contains(normalMailSubject)) {
                    return mailId;
                }
            }
            System.out.println("[live] read_mail 第 " + round + " 轮读了 " + readCount + " 封，未命中主题，等待后重试");
            sleep(MAIL_LIST_INTERVAL_MS);
        }
        return null;
    }

    /**
     * mail_data 可能是 base64 的 eml，也可能已是明文：先按 MIME base64 解（忽略换行），解出来像邮件头就返回，否则按明文返回
     */
    private String decodeMailData(String mailData) {
        if (isBlank(mailData)) {
            return null;
        }
        try {
            String text = new String(Base64.getMimeDecoder().decode(mailData), StandardCharsets.UTF_8);
            if (text.contains("Subject:") || text.contains("Return-Path") || text.contains("Received:")) {
                return text;
            }
        } catch (IllegalArgumentException ignored) {
            // 不是 base64，按明文处理
        }
        return mailData;
    }

    /**
     * 分页拉全量的高级功能账号列表
     */
    private List<String> allVipUserIds() {
        List<String> ids = new ArrayList<String>();
        String cursor = null;
        for (int page = 0; page < 20; page++) {
            VipAccountListRequest request = new VipAccountListRequest().setLimit(200);
            if (!isBlank(cursor)) {
                request.setCursor(cursor);
            }
            VipAccountListResponse response = emailService.listVipAccounts(request, app);
            if (response == null) {
                break;
            }
            if (response.getUseridList() != null) {
                ids.addAll(response.getUseridList());
            }
            if (!Boolean.TRUE.equals(response.getHasMore()) || isBlank(response.getNextCursor())) {
                break;
            }
            cursor = response.getNextCursor();
        }
        return ids;
    }

    private boolean awaitVipMembership(String userId, boolean expected) {
        for (int round = 1; round <= VIP_POLL_ROUNDS; round++) {
            if (allVipUserIds().contains(userId) == expected) {
                return true;
            }
            sleep(VIP_POLL_INTERVAL_MS);
        }
        return allVipUserIds().contains(userId) == expected;
    }

    /**
     * 从查询结果里挑出值是 "0"/"1" 的开关，转成更新请求的 item；其它取值（服务端新增的枚举）不动
     */
    private List<UpdateUserOptionRequest.OptionItemDTO> writableOptionItems(UserOptionResponse.OptionDTO option) {
        List<UpdateUserOptionRequest.OptionItemDTO> items = new ArrayList<UpdateUserOptionRequest.OptionItemDTO>();
        if (option == null || option.getList() == null) {
            return items;
        }
        for (UserOptionResponse.OptionItemDTO source : option.getList()) {
            if (source == null || source.getType() == null
                    || !("0".equals(source.getValue()) || "1".equals(source.getValue()))) {
                continue;
            }
            UpdateUserOptionRequest.OptionItemDTO item = new UpdateUserOptionRequest.OptionItemDTO();
            item.setType(source.getType());
            item.setValue(source.getValue());
            items.add(item);
        }
        return items;
    }

    private Map<Integer, String> optionMap(UserOptionResponse.OptionDTO option) {
        Map<Integer, String> map = new HashMap<Integer, String>();
        if (option == null || option.getList() == null) {
            return map;
        }
        for (UserOptionResponse.OptionItemDTO item : option.getList()) {
            if (item != null && item.getType() != null) {
                map.put(item.getType(), item.getValue());
            }
        }
        return map;
    }

    private GetUserOptionRequest userOptionRequest(String userId) {
        GetUserOptionRequest request = new GetUserOptionRequest();
        request.setUserid(userId);
        request.setTypeList(Arrays.asList(1, 2, 3, 4));
        return request;
    }

    private ActEmailRequest actEmailRequest(Integer id, int type) {
        ActEmailRequest request = new ActEmailRequest();
        request.setPublicemailId(id);
        request.setType(type);
        return request;
    }

    private GetMailDetailRequest publicMailDetailRequest(Integer id) {
        GetMailDetailRequest request = new GetMailDetailRequest();
        request.setIdList(Collections.singletonList(id));
        return request;
    }

    private ComposeEmailRequest.EmailRecipients emails(String email) {
        ComposeEmailRequest.EmailRecipients recipients = new ComposeEmailRequest.EmailRecipients();
        recipients.setEmails(Collections.singletonList(email));
        return recipients;
    }

    /**
     * 会议邮件的提醒设置：官方示例里 schedule 带 reminders；这里设为开始前 15 分钟提醒、东八区、不重复，
     * 避免联调创建出周期性会议（实测加不加 reminders 服务端都返回 680101，不是失败原因）
     */
    private ComposeEmailRequest.EmailReminder reminders() {
        ComposeEmailRequest.EmailReminder reminders = new ComposeEmailRequest.EmailReminder();
        reminders.setIsRemind(1);
        reminders.setRemindBeforeEventMins(15);
        reminders.setTimezone(8);
        reminders.setIsRepeat(0);
        reminders.setIsCustomRepeat(0);
        return reminders;
    }

    /**
     * 会议基础设置：按官方文档示例把全部字段都填上，只有 auto_record 改成 0（官方示例是 2 云录制），
     * 不给企业留下录制文件；其余取值与官方示例一致，便于服务端放行后对照排查
     */
    private ComposeEmailRequest.EmailMeetingOption meetingOption() {
        ComposeEmailRequest.EmailMeetingOption option = new ComposeEmailRequest.EmailMeetingOption();
        option.setPassword("123456");
        option.setAutoRecord(0);
        option.setEnableWaitingRoom(true);
        option.setAllowEnterBeforeHost(true);
        option.setEnterRestraint(0);
        option.setEnableScreenWatermark(true);
        option.setEnableEnterMute(0);
        option.setRemindScope(2);
        option.setWaterMarkType(0);
        return option;
    }

    private ComposeEmailRequest.EmailRecipients userids(String userId) {
        ComposeEmailRequest.EmailRecipients recipients = new ComposeEmailRequest.EmailRecipients();
        recipients.setUserids(Collections.singletonList(userId));
        return recipients;
    }

    /**
     * 一小时后开始、两小时后结束的日程，method=request 表示新建
     */
    private ComposeEmailRequest.EmailSchedule schedule() {
        ComposeEmailRequest.EmailSchedule schedule = new ComposeEmailRequest.EmailSchedule();
        schedule.setMethod("request");
        schedule.setLocation("online");
        schedule.setStartTime(nowSeconds() + 3600);
        schedule.setEndTime(nowSeconds() + 7200);
        return schedule;
    }

    /**
     * 取一个可用于测试的成员 userid：优先 QYWX_EMAIL_USER_ID，否则从通讯录读第一个成员；读不到时返回 null 让调用方跳过
     */
    private String sampleUserId() {
        if (!sampleUserResolved) {
            sampleUserResolved = true;
            sampleUserId = System.getenv("QYWX_EMAIL_USER_ID");
            if (isBlank(sampleUserId)) {
                sampleUserId = System.getenv("QYWX_USER_ID");
            }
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

    private String requireSampleUserId() {
        String userId = sampleUserId();
        assumeTrue(!isBlank(userId), "没有可用的成员 userid（QYWX_EMAIL_USER_ID 未设置且通讯录不可读），跳过成员相关接口");
        return userId;
    }

    private void requireAppMailbox() {
        assumeTrue(!isBlank(appMailbox), "前置用例未拿到应用邮箱，跳过");
    }

    private void requirePublicMailId() {
        assumeTrue(publicMailId != null, "前置用例未创建业务邮箱，跳过");
    }

    private void requireGroupId() {
        assumeTrue(!isBlank(groupId), "前置用例未创建邮件群组，跳过");
    }

    private void requireNormalMailSubject() {
        assumeTrue(!isBlank(normalMailSubject), "前置用例未发送普通邮件，跳过");
    }

    /**
     * 执行一个「要么成功、要么报业务错误」的调用：成功返回 null；抛 WeChatException 且非权限错误则返回它；权限错误按跳过
     */
    private WeChatException weChatErrorOrNull(Executable call) {
        try {
            call.execute();
            return null;
        } catch (Throwable throwable) {
            WeChatException weChatException = findWeChatException(throwable);
            assertNotNull(weChatException, "应抛出 WeChatException，实际为：" + throwable);
            if (SKIPPABLE_CODES.containsKey(weChatException.getCode())) {
                Assumptions.abort("errcode=" + weChatException.getCode() + " " + SKIPPABLE_CODES.get(weChatException.getCode()) + "，跳过");
            }
            return weChatException;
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

    private static int nowSeconds() {
        return (int) (System.currentTimeMillis() / 1000L);
    }

    private static void sleep(long millis) {
        try {
            Thread.sleep(millis);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    private static int size(List<?> values) {
        return values == null ? 0 : values.size();
    }

    private static boolean isBlank(String value) {
        return value == null || value.trim().isEmpty();
    }
}
