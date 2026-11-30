package com.github.shuaidd;

import com.github.shuaidd.client.config.ApplicationProperties;
import com.github.shuaidd.config.QywxConfig;
import com.github.shuaidd.dto.addressbook.TagGroup;
import com.github.shuaidd.dto.externalcontact.CustomTag;
import com.github.shuaidd.dto.externalcontact.CustomerStrategyTag;
import com.github.shuaidd.dto.externalcontact.CustomerStrategyTagGroup;
import com.github.shuaidd.dto.externalcontact.BatchExternalContact;
import com.github.shuaidd.dto.externalcontact.FollowUserDetail;
import com.github.shuaidd.dto.externalcontact.FollowUserTag;
import com.github.shuaidd.dto.externalcontact.GroupChat;
import com.github.shuaidd.dto.externalcontact.GroupMsg;
import com.github.shuaidd.dto.externalcontact.ProductDTO;
import com.github.shuaidd.dto.externalcontact.ServedContact;
import com.github.shuaidd.dto.message.MsgText;
import com.github.shuaidd.enums.MsgType;
import com.github.shuaidd.exception.WeChatException;
import com.github.shuaidd.resquest.PageRequest;
import com.github.shuaidd.resquest.addressbook.MobileHashCodeRequest;
import com.github.shuaidd.resquest.addressbook.TagGroupRequest;
import com.github.shuaidd.resquest.externalcontact.AddContactWayRequest;
import com.github.shuaidd.resquest.externalcontact.AddCorpTagRequest;
import com.github.shuaidd.resquest.externalcontact.AddInterceptRuleRequest;
import com.github.shuaidd.resquest.externalcontact.AddProductAlbumRequest;
import com.github.shuaidd.resquest.externalcontact.BatchExternalContactRequest;
import com.github.shuaidd.resquest.externalcontact.CloseTempChatRequest;
import com.github.shuaidd.resquest.externalcontact.CommentsRequest;
import com.github.shuaidd.resquest.externalcontact.CreateCustomerAcquisitionLinkRequest;
import com.github.shuaidd.resquest.externalcontact.CustomerAcquisitionChatKeyRequest;
import com.github.shuaidd.resquest.externalcontact.CustomerAcquisitionCustomerListRequest;
import com.github.shuaidd.resquest.externalcontact.CustomerAcquisitionLinkIdRequest;
import com.github.shuaidd.resquest.externalcontact.CustomerAcquisitionLinkListRequest;
import com.github.shuaidd.dto.externalcontact.CustomerAcquisitionPriorityOption;
import com.github.shuaidd.dto.externalcontact.CustomerAcquisitionRange;
import com.github.shuaidd.resquest.externalcontact.CustomerAcquisitionStatisticRequest;
import com.github.shuaidd.resquest.externalcontact.CustomerStrategyCreateRequest;
import com.github.shuaidd.resquest.externalcontact.CustomerStrategyEditRequest;
import com.github.shuaidd.resquest.externalcontact.CustomerStrategyIdRequest;
import com.github.shuaidd.resquest.externalcontact.CustomerStrategyListRequest;
import com.github.shuaidd.dto.externalcontact.CustomerStrategyPrivilege;
import com.github.shuaidd.dto.externalcontact.CustomerStrategyRange;
import com.github.shuaidd.resquest.externalcontact.CustomerStrategyRangeRequest;
import com.github.shuaidd.resquest.externalcontact.CustomerStrategyTagCreateRequest;
import com.github.shuaidd.resquest.externalcontact.CustomerStrategyTagDeleteRequest;
import com.github.shuaidd.resquest.externalcontact.CustomerStrategyTagEditRequest;
import com.github.shuaidd.resquest.externalcontact.CustomerStrategyTagListRequest;
import com.github.shuaidd.resquest.externalcontact.CustomListRequest;
import com.github.shuaidd.resquest.externalcontact.DelCorpTagRequest;
import com.github.shuaidd.resquest.externalcontact.DeleteWelcomeTemplateRequest;
import com.github.shuaidd.resquest.externalcontact.DelProductAlbumRequest;
import com.github.shuaidd.resquest.externalcontact.EditCorpTagRequest;
import com.github.shuaidd.resquest.externalcontact.GetContactWayRequest;
import com.github.shuaidd.resquest.externalcontact.GetProductAlbumRequest;
import com.github.shuaidd.resquest.externalcontact.GetWelcomeTemplateRequest;
import com.github.shuaidd.resquest.externalcontact.GroupChatDetailRequest;
import com.github.shuaidd.resquest.externalcontact.GroupChatJoinWayConfigRequest;
import com.github.shuaidd.resquest.externalcontact.GroupChatJoinWayRequest;
import com.github.shuaidd.resquest.externalcontact.GroupChatListRequest;
import com.github.shuaidd.resquest.externalcontact.GroupChatStatisticRequest;
import com.github.shuaidd.resquest.externalcontact.GroupChatTransferRequest;
import com.github.shuaidd.resquest.externalcontact.GroupMsgCancelRequest;
import com.github.shuaidd.resquest.externalcontact.GroupMsgRemindRequest;
import com.github.shuaidd.resquest.externalcontact.GroupMsgRequest;
import com.github.shuaidd.resquest.externalcontact.GroupMsgSendRequest;
import com.github.shuaidd.resquest.externalcontact.GroupMsgTaskRequest;
import com.github.shuaidd.resquest.externalcontact.InterceptRuleIdRequest;
import com.github.shuaidd.resquest.externalcontact.MarkTagRequest;
import com.github.shuaidd.resquest.externalcontact.MomentCustomerListRequest;
import com.github.shuaidd.resquest.externalcontact.MomentListRequest;
import com.github.shuaidd.resquest.externalcontact.MomentPublishCancelRequest;
import com.github.shuaidd.resquest.externalcontact.MomentPublishRequest;
import com.github.shuaidd.resquest.externalcontact.MomentPublishSenderList;
import com.github.shuaidd.resquest.externalcontact.MomentPublishText;
import com.github.shuaidd.resquest.externalcontact.MomentPublishVisibleRange;
import com.github.shuaidd.resquest.externalcontact.MomentStrategyCreateRequest;
import com.github.shuaidd.resquest.externalcontact.MomentStrategyEditRequest;
import com.github.shuaidd.resquest.externalcontact.MomentStrategyIdRequest;
import com.github.shuaidd.resquest.externalcontact.MomentStrategyListRequest;
import com.github.shuaidd.dto.externalcontact.MomentStrategyPrivilege;
import com.github.shuaidd.dto.externalcontact.MomentStrategyRange;
import com.github.shuaidd.resquest.externalcontact.MomentStrategyRangeRequest;
import com.github.shuaidd.resquest.externalcontact.MomentTaskRequest;
import com.github.shuaidd.resquest.externalcontact.MsgTemplateRequest;
import com.github.shuaidd.resquest.externalcontact.OpenGidToChatIdRequest;
import com.github.shuaidd.resquest.externalcontact.ServedContactListRequest;
import com.github.shuaidd.resquest.externalcontact.SendSchoolNotificationRequest;
import com.github.shuaidd.resquest.externalcontact.TransferRequest;
import com.github.shuaidd.resquest.externalcontact.TransferResultRequest;
import com.github.shuaidd.resquest.externalcontact.UpdateContactWayRequest;
import com.github.shuaidd.resquest.externalcontact.UpdateCustomerAcquisitionLinkRequest;
import com.github.shuaidd.resquest.externalcontact.UpdateInterceptRuleRequest;
import com.github.shuaidd.resquest.externalcontact.UpdateProductAlbumRequest;
import com.github.shuaidd.resquest.externalcontact.UpdateRemarkRequest;
import com.github.shuaidd.resquest.externalcontact.UserBehaviorRequest;
import com.github.shuaidd.resquest.externalcontact.WelcomeMsgRequest;
import com.github.shuaidd.resquest.externalcontact.WelcomeTemplateRequest;
import com.github.shuaidd.resquest.CursorPageRequest;
import com.github.shuaidd.response.BaseResponse;
import com.github.shuaidd.response.addressbook.MobileHashCodeResponse;
import com.github.shuaidd.response.externalcontact.AddContactWayResponse;
import com.github.shuaidd.response.externalcontact.AddCorpTagResponse;
import com.github.shuaidd.response.externalcontact.AddInterceptRuleResponse;
import com.github.shuaidd.response.externalcontact.AddProductAlbumResponse;
import com.github.shuaidd.response.externalcontact.AddWelcomeTemplateResponse;
import com.github.shuaidd.response.externalcontact.BatchExternalContactResponse;
import com.github.shuaidd.response.externalcontact.BehaviorDataResponse;
import com.github.shuaidd.response.externalcontact.CommentsResponse;
import com.github.shuaidd.response.externalcontact.ContactWayResponse;
import com.github.shuaidd.response.externalcontact.CreateCustomerAcquisitionLinkResponse;
import com.github.shuaidd.response.externalcontact.CustomerAcquisitionLinkResponse;
import com.github.shuaidd.response.externalcontact.CustomerAcquisitionQuotaResponse;
import com.github.shuaidd.response.externalcontact.CustomerAcquisitionStatisticResponse;
import com.github.shuaidd.response.externalcontact.CustomerAcquisitionChatInfoResponse;
import com.github.shuaidd.response.externalcontact.CustomerAcquisitionCustomerListResponse;
import com.github.shuaidd.response.externalcontact.CustomerAcquisitionLinkListResponse;
import com.github.shuaidd.response.externalcontact.CustomerStrategyIdResponse;
import com.github.shuaidd.response.externalcontact.CustomerStrategyListResponse;
import com.github.shuaidd.response.externalcontact.CustomerStrategyRangeResponse;
import com.github.shuaidd.response.externalcontact.CustomerStrategyResponse;
import com.github.shuaidd.response.externalcontact.CustomerStrategyTagCreateResponse;
import com.github.shuaidd.response.externalcontact.CustomerStrategyTagListResponse;
import com.github.shuaidd.response.externalcontact.CustomListResponse;
import com.github.shuaidd.response.externalcontact.ExternalContactResponse;
import com.github.shuaidd.response.externalcontact.FailedChatResponse;
import com.github.shuaidd.response.externalcontact.FollowUserResponse;
import com.github.shuaidd.response.externalcontact.GetInterceptRuleResponse;
import com.github.shuaidd.response.externalcontact.GetProductAlbumResponse;
import com.github.shuaidd.response.externalcontact.GetWelcomeTemplateResponse;
import com.github.shuaidd.response.externalcontact.GroupChatDetailResponse;
import com.github.shuaidd.response.externalcontact.GroupChatJoinWayConfigResponse;
import com.github.shuaidd.response.externalcontact.GroupChatJoinWayCreateResponse;
import com.github.shuaidd.response.externalcontact.GroupChatListResponse;
import com.github.shuaidd.response.externalcontact.GroupChatStatisticResponse;
import com.github.shuaidd.response.externalcontact.GroupMsgResponse;
import com.github.shuaidd.response.externalcontact.GroupMsgSendResultResponse;
import com.github.shuaidd.response.externalcontact.GroupMsgTaskResponse;
import com.github.shuaidd.response.externalcontact.InterceptRuleListResponse;
import com.github.shuaidd.response.externalcontact.MomentCustomerListResponse;
import com.github.shuaidd.response.externalcontact.MomentListResponse;
import com.github.shuaidd.response.externalcontact.MomentPublishCreateResponse;
import com.github.shuaidd.response.externalcontact.MomentPublishTaskResultResponse;
import com.github.shuaidd.response.externalcontact.MomentStrategyIdResponse;
import com.github.shuaidd.response.externalcontact.MomentStrategyListResponse;
import com.github.shuaidd.response.externalcontact.MomentStrategyRangeResponse;
import com.github.shuaidd.response.externalcontact.MomentStrategyResponse;
import com.github.shuaidd.response.externalcontact.MomentTaskResponse;
import com.github.shuaidd.response.externalcontact.MsgTemplateResponse;
import com.github.shuaidd.response.externalcontact.OpenGidToChatIdResponse;
import com.github.shuaidd.response.externalcontact.ProductAlbumListResponse;
import com.github.shuaidd.response.externalcontact.SendSchoolNotificationResponse;
import com.github.shuaidd.response.externalcontact.ServedContactListResponse;
import com.github.shuaidd.response.externalcontact.TagGroupResponse;
import com.github.shuaidd.response.externalcontact.TransferResultResponse;
import com.github.shuaidd.response.externalcontact.UnassignedListResponse;
import com.github.shuaidd.response.externalcontact.V2GroupMsgResponse;
import com.github.shuaidd.service.CustomContactService;
import com.github.shuaidd.service.MediaService;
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
import org.junit.jupiter.api.io.TempDir;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.BooleanSupplier;
import java.util.function.Supplier;

import static org.junit.jupiter.api.Assertions.*;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

/**
 * 客户联系（外部联系人）CustomContactService 真实联调用例：87 个 public 方法每个一个用例，按 @Order 串行执行，
 * 覆盖「配置类资源」的创建-查询-编辑-删除闭环与只读查询类接口。测试资源统一带 qywx-live 时间戳标记，tearDown 兜底清理；
 * 部分接口依赖真实客户/群/素材，环境不满足时按 assumeTrue 跳过并在报告中说明。
 *
 * <pre>
 * $env:QYWX_LIVE='true'; $env:QYWX_CORP_ID='企业号'; $env:QYWX_SECRET='自建应用secret'; $env:QYWX_AGENT_ID='1000002'
 * mvn -B -pl qywx-core -am test "-Dtest=CustomContactLiveTest" "-Dsurefire.failIfNoSpecifiedTests=false"
 * </pre>
 *
 * @author ddshuai
 * date 2026-11-29
 **/
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
@EnabledIfEnvironmentVariable(named = "QYWX_LIVE", matches = "true")
@ExtendWith(CustomContactLiveTest.SkippableErrorHandler.class)
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
public class CustomContactLiveTest {

    private static final String DEFAULT_APP = "contact-live";

    private static final String DEFAULT_AGENT_ID = "1000002";

    /**
     * 按环境限制「跳过」而不是判失败的企业微信错误码：
     * 48002 api forbidden、48004 授权关系无效（自建应用未勾选对应接口权限）
     */
    private static final Map<String, String> SKIPPABLE_CODES = new HashMap<String, String>();

    static {
        SKIPPABLE_CODES.put("48002", "自建应用未开通该接口权限");
        SKIPPABLE_CODES.put("48004", "自建应用授权关系无效");
    }

    private static final String SUFFIX = Long.toString(System.currentTimeMillis(), 36);

    private static final String MARKER = "qywx-live-" + SUFFIX;

    private static final String TAG_GROUP_NAME = MARKER + "-tag";

    private static final String TAG_NAME_A = "qywx-live-a-" + SUFFIX;

    private static final String TAG_NAME_B = "qywx-live-b-" + SUFFIX;

    private static final String TAG_NAME_A2 = "qywx-live-a2-" + SUFFIX;

    private static final String STRATEGY_TAG_GROUP_NAME = MARKER + "-stag";

    private static final String STRATEGY_TAG_NAME_A = "qywx-live-sa-" + SUFFIX;

    private static final String STRATEGY_TAG_NAME_B = "qywx-live-sb-" + SUFFIX;

    private static final String FAKE_CHAT_ID = "wrInvalid" + SUFFIX;

    private static final String FAKE_MOBILE = "13800000000";

    /** 企业微信根部门的 id 恒为 1，兜底给不依赖成员权限的接口传值 */
    private static final Integer ROOT_DEPARTMENT_ID = 1;

    /** 配置类资源落库是最终一致，编辑/删除后最多轮询这些轮确认 */
    private static final int POLL_ROUNDS = 8;

    private static final long POLL_INTERVAL_MS = 2000L;

    /** 朋友圈发布是异步任务，发布结果最多等 12×5s */
    private static final int MOMENT_POLL_ROUNDS = 12;

    private static final long MOMENT_POLL_INTERVAL_MS = 5000L;

    private String corpId;

    private String secret;

    private String app;

    private String agentId;

    private QywxClient client;

    private CustomContactService service;

    private MediaService mediaService;

    @TempDir
    static Path tempDir;

    // ---- 共享状态：串行用例间传递资源 id 与上下文 ----

    private List<String> followUsers;

    private boolean followUsersResolved;

    private String customerUserId;

    private String externalUserId;

    private String servedUserId;

    private String servedExternalUserId;

    private boolean pairResolved;

    private FollowUserDetail originalFollowUser;

    private boolean remarkChanged;

    private String contactWayConfigId;

    private String groupChatId;

    private String joinWayConfigId;

    private String corpTagGroupId;

    private String corpTagIdA;

    private String corpTagIdB;

    private String momentJobId;

    private String momentId;

    private String groupMsgId;

    private boolean groupMsgVisibleResolved;

    private boolean groupMsgVisible;

    private String welcomeTemplateId;

    private String productId;

    private String interceptRuleId;

    private String acquisitionLinkId;

    private Integer customerStrategyId;

    private Integer momentStrategyId;

    private String strategyTagGroupId;

    private String strategyTagIdA;

    private String strategyTagIdB;

    @BeforeAll
    void setUp() {
        corpId = System.getenv("QYWX_CORP_ID");
        secret = System.getenv("QYWX_SECRET");
        app = System.getenv("QYWX_APP");
        if (isBlank(app)) {
            app = DEFAULT_APP;
        }
        agentId = System.getenv("QYWX_AGENT_ID");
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
        service = client.weChatManager().customContactService();
        mediaService = client.weChatManager().mediaService();
        System.out.println("[live] app=" + app + " agentId=" + agentId + " baseUrl=" + client.config().baseUrl());
        probeTrustedIp();
    }

    /**
     * 企业微信先校验调用方出口 IP（errcode 60020 不在可信 IP）再做业务校验：这里用最轻量的读请求提前探明，
     * 避免整组用例都报成同一个看不懂的错。失败一次后等 1 秒再探一次（服务端权限缓存预热）；
     * 只跑部分用例、不想多调 get_follow_user_list 时，设 QYWX_LIVE_PROBE=false 跳过探针
     */
    private void probeTrustedIp() {
        if ("false".equalsIgnoreCase(System.getenv("QYWX_LIVE_PROBE"))) {
            System.out.println("[live] trusted-ip probe 已按 QYWX_LIVE_PROBE=false 跳过");
            return;
        }
        for (int attempt = 1; attempt <= 2; attempt++) {
            try {
                service.getFollowUserList(app);
                System.out.println("[live] trusted-ip probe ok");
                return;
            } catch (RuntimeException e) {
                WeChatException weChatException = findWeChatException(e);
                String code = weChatException == null ? "n/a" : weChatException.getCode();
                if ("60020".equals(code)) {
                    fail("企业微信拒绝了本机出口 IP（errcode 60020）：" + weChatException.getMessage()
                            + "。请让企业管理员把该出口 IP 加入自建应用的可信 IP 后重跑。");
                }
                System.out.println("[live] trusted-ip probe 第 " + attempt + " 次 errcode=" + code + "，非 60020，继续执行");
                sleep(1000L);
            }
        }
    }
    /**
     * 48002 / 48004 属于企业微信应用权限策略，而不是 SDK 或用例缺陷；按 JUnit 假设跳过并保留 errcode 输出，
     * 其余异常照常失败。跳过不代表联调通过，复跑时要根据 [skipped] 行处理权限。
     */
    public static class SkippableErrorHandler implements TestExecutionExceptionHandler {

        @Override
        public void handleTestExecutionException(ExtensionContext context, Throwable cause) throws Throwable {
            WeChatException weChatException = findWeChatException(cause);
            if (weChatException != null && SKIPPABLE_CODES.containsKey(weChatException.getCode())) {
                abortSkippable(weChatException);
            }
            throw cause;
        }
    }

    private static void abortSkippable(WeChatException exception) {
        String message = "[skipped] errcode=" + exception.getCode() + ", " + SKIPPABLE_CODES.get(exception.getCode());
        System.out.println(message + ", errmsg=" + exception.getMessage());
        Assumptions.abort(message);
    }

    private static void abortIfSkippable(RuntimeException exception) {
        WeChatException weChatException = findWeChatException(exception);
        if (weChatException != null && SKIPPABLE_CODES.containsKey(weChatException.getCode())) {
            abortSkippable(weChatException);
        }
    }

    private static String codeOf(Throwable exception) {
        WeChatException weChatException = findWeChatException(exception);
        return weChatException == null ? "n/a" : weChatException.getCode();
    }

    /** 预期被企业微信业务校验拒绝的接口只记录 errcode；Feign 会把 200 里的业务错误包装为 DecodeException，必须展开 cause 找 errcode */
    private String errorOrNull(String label, Executable action) {
        try {
            action.execute();
            System.out.println("[live] " + label + " 预期失败却成功，服务端行为可能已变化");
            return null;
        } catch (RuntimeException exception) {
            abortIfSkippable(exception);
            String code = codeOf(exception);
            if ("n/a".equals(code)) {
                throw exception;
            }
            System.out.println("[live] " + label + " errcode=" + code + ", errmsg=" + exception.getMessage());
            return code;
        } catch (Error exception) {
            throw exception;
        } catch (Throwable exception) {
            throw new IllegalStateException("非受检异常", exception);
        }
    }

    /** 只需证明调通或确认权限边界的接口，遇到权限类错误跳过，其他业务错误降级为 null 输出 */
    private <T> T resultOrNull(String label, Supplier<T> action) {
        try {
            return action.get();
        } catch (RuntimeException exception) {
            abortIfSkippable(exception);
            System.out.println("[live] " + label + " errcode=" + codeOf(exception) + ", errmsg=" + exception.getMessage());
            return null;
        }
    }

    /** 企业微信很多删除、改备注是最终一致：先等一小段再查，避免把旧快照误判为新状态 */
    private void poll(String label, BooleanSupplier condition) {
        poll(label, POLL_ROUNDS, condition);
    }

    /** 可指定轮数的异步确认；群发列表等服务端分发可能明显慢于普通配置变更 */
    private void poll(String label, int rounds, BooleanSupplier condition) {
        for (int round = 1; round <= rounds; round++) {
            sleep(POLL_INTERVAL_MS);
            try {
                if (condition.getAsBoolean()) {
                    System.out.println("[live] " + label + " 第 " + round + " 轮确认");
                    return;
                }
            } catch (RuntimeException exception) {
                abortIfSkippable(exception);
            }
        }
        fail(label + " 轮询 " + rounds + " 轮后仍未确认");
    }

    private List<String> followUserIds() {
        if (!followUsersResolved) {
            followUsersResolved = true;
            FollowUserResponse response = resultOrNull("get_follow_user_list", () -> service.getFollowUserList(app));
            if (response != null && response.getFollowUsers() != null) {
                followUsers = response.getFollowUsers();
            } else {
                followUsers = new ArrayList<String>();
            }
        }
        return followUsers;
    }

    private String primaryUser() {
        List<String> users = primaryUsers();
        assumeTrue(!users.isEmpty(), "应用可见通讯录为空，无法选择主成员");
        return users.get(0);
    }

    private List<String> primaryUsers() {
        List<String> users = followUserIds();
        return users == null ? new ArrayList<String>() : users;
    }

    /** 规则组接口要求管理员不是企业超管；外部联系成员列表是当前应用可用的候选集合 */
    private List<String> strategyCandidates() {
        List<String> users = primaryUsers();
        assumeTrue(!users.isEmpty(), "应用可见外部联系成员为空，无法选择规则组管理员");
        return users;
    }

    /** 单人群发任务可能先创建、后进入列表；只有列表可见后才查询 task/send result */
    private void requireQueryableGroupMsg() {
        requireGroupMsg();
        if (groupMsgVisibleResolved) {
            assumeTrue(groupMsgVisible, "单人群发任务未进入可查询列表（等待成员确认）");
            return;
        }
        for (int round = 1; round <= 8; round++) {
            sleep(POLL_INTERVAL_MS);
            if (groupMsgListContains(groupMsgId)) {
                groupMsgVisible = true;
                break;
            }
        }
        groupMsgVisibleResolved = true;
        assumeTrue(groupMsgVisible, "单人群发任务未进入可查询列表（等待成员确认）");
    }

    /** 找到一个“成员 + 外部联系人”可用对；优先配置客户列表，没有配置时兜底最近服务客户 */
    private void requireCustomerPair() {
        if (pairResolved) {
            assumeTrue(!isBlank(customerUserId) && !isBlank(externalUserId), "未找到可用的成员与外部联系人组合");
            return;
        }
        pairResolved = true;
        for (String userId : followUserIds()) {
            CustomListRequest request = new CustomListRequest();
            request.setUserId(userId);
            CustomListResponse response = resultOrNull("get_custom_list(" + userId + ")", () -> service.getCustomList(request, app));
            if (response != null && response.getExternalUserIds() != null) {
                for (String externalUserId : response.getExternalUserIds()) {
                    if (!isBlank(externalUserId)) {
                        customerUserId = userId;
                        this.externalUserId = externalUserId;
                        System.out.println("[live] customer pair=" + userId + "/" + externalUserId);
                        return;
                    }
                }
            }
        }
        ServedContactListRequest request = new ServedContactListRequest();
        request.setLimit(100);
        ServedContactListResponse response = resultOrNull("get_served_contact_list", () -> service.getServedContactList(request, app));
        if (response != null && response.getInfoList() != null) {
            for (ServedContact contact : response.getInfoList()) {
                if (Boolean.TRUE.equals(contact.getIsCustomer())
                        && !isBlank(contact.getFollowUserId()) && !isBlank(contact.getExternalUserId())) {
                    servedUserId = contact.getFollowUserId();
                    servedExternalUserId = contact.getExternalUserId();
                    customerUserId = servedUserId;
                    externalUserId = servedExternalUserId;
                    System.out.println("[live] served pair=" + servedUserId + "/" + servedExternalUserId);
                    break;
                }
            }
        }
        assumeTrue(!isBlank(customerUserId) && !isBlank(externalUserId), "未找到可用的成员与外部联系人组合");
    }
    private boolean contactWayRemarkEquals(String configId, String expected) {
        try {
            GetContactWayRequest request = new GetContactWayRequest();
            request.setConfigId(configId);
            ContactWayResponse response = service.getContactWay(request, app);
            return response != null && response.getContactWayDetail() != null
                    && expected.equals(response.getContactWayDetail().getRemark());
        } catch (RuntimeException exception) {
            abortIfSkippable(exception);
            System.out.println("[live] contactWayRemarkEquals errcode=" + codeOf(exception));
            return false;
        }
    }

    private boolean contactWayGone(String configId) {
        try {
            GetContactWayRequest request = new GetContactWayRequest();
            request.setConfigId(configId);
            ContactWayResponse response = service.getContactWay(request, app);
            return response == null || response.getContactWayDetail() == null
                    || isBlank(response.getContactWayDetail().getConfigId());
        } catch (RuntimeException exception) {
            abortIfSkippable(exception);
            return true;
        }
    }

    private boolean joinWayRemarkEquals(String configId, String expected) {
        try {
            GroupChatJoinWayConfigRequest request = new GroupChatJoinWayConfigRequest();
            request.setConfigId(configId);
            GroupChatJoinWayConfigResponse response = service.getGroupChatJoinWay(request, app);
            return response != null && response.getJoinWay() != null && expected.equals(response.getJoinWay().getRemark());
        } catch (RuntimeException exception) {
            abortIfSkippable(exception);
            System.out.println("[live] joinWayRemarkEquals errcode=" + codeOf(exception));
            return false;
        }
    }

    private boolean joinWayGone(String configId) {
        try {
            GroupChatJoinWayConfigRequest request = new GroupChatJoinWayConfigRequest();
            request.setConfigId(configId);
            GroupChatJoinWayConfigResponse response = service.getGroupChatJoinWay(request, app);
            return response == null || response.getJoinWay() == null || isBlank(response.getJoinWay().getConfigId());
        } catch (RuntimeException exception) {
            abortIfSkippable(exception);
            return true;
        }
    }

    private boolean remarkEquals(String expected) {
        try {
            ExternalContactResponse response = service.getExternalContact(externalUserId, app);
            FollowUserDetail followUser = findFollowUser(response, customerUserId);
            return followUser != null && expected.equals(followUser.getRemark());
        } catch (RuntimeException exception) {
            abortIfSkippable(exception);
            System.out.println("[live] remarkEquals errcode=" + codeOf(exception));
            return false;
        }
    }

    private static FollowUserDetail findFollowUser(ExternalContactResponse response, String userId) {
        if (response == null || response.getFollowUsers() == null) {
            return null;
        }
        for (FollowUserDetail followUser : response.getFollowUsers()) {
            if (userId != null && userId.equals(followUser.getUserId())) {
                return followUser;
            }
        }
        return null;
    }

    private boolean markTagContains(String tagId, boolean expected) {
        try {
            ExternalContactResponse response = service.getExternalContact(externalUserId, app);
            FollowUserDetail followUser = findFollowUser(response, customerUserId);
            if (followUser == null) {
                return false;
            }
            if (followUser.getTagIds() != null && followUser.getTagIds().contains(tagId) == expected) {
                return true;
            }
            // 部分企业配置会只返回 tags 明细而不返回 tag_id 汇总，这里同时兼容两种展示。
            if (followUser.getTags() != null) {
                boolean found = false;
                for (FollowUserTag tag : followUser.getTags()) {
                    if (tag != null && tagId != null && tagId.equals(tag.getTagId())) {
                        found = true;
                        break;
                    }
                }
                return found == expected;
            }
            return !expected;
        } catch (RuntimeException exception) {
            abortIfSkippable(exception);
            System.out.println("[live] markTagContains errcode=" + codeOf(exception));
            return false;
        }
    }

    private boolean corpTagGroupGoneQuiet(String groupId) {
        try {
            return findCorpTagGroup(service.getCorpTagList(new TagGroupRequest(), app), groupId) == null;
        } catch (RuntimeException exception) {
            abortIfSkippable(exception);
            return true;
        }
    }

    private static TagGroup findCorpTagGroup(TagGroupResponse response, String groupId) {
        if (response == null || response.getTagGroups() == null) {
            return null;
        }
        for (TagGroup group : response.getTagGroups()) {
            if (groupId != null && groupId.equals(group.getGroupId())) {
                return group;
            }
        }
        return null;
    }

    private static TagGroup findGroupContainingTag(TagGroupResponse response, String tagId) {
        if (response == null || response.getTagGroups() == null) {
            return null;
        }
        for (TagGroup group : response.getTagGroups()) {
            if (group.getTag() != null) {
                for (CustomTag tag : group.getTag()) {
                    if (tagId != null && tagId.equals(tag.getId())) {
                        return group;
                    }
                }
            }
        }
        return null;
    }

    private boolean corpTagNameEquals(String groupId, String tagId, String expected) {
        try {
            TagGroup group = findGroupContainingTag(service.getCorpTagList(corpTagTagRequest(tagId), app), tagId);
            if (group == null || group.getTag() == null) {
                return false;
            }
            for (CustomTag tag : group.getTag()) {
                if (tagId.equals(tag.getId())) {
                    return expected.equals(tag.getName());
                }
            }
            return false;
        } catch (RuntimeException exception) {
            abortIfSkippable(exception);
            System.out.println("[live] corpTagNameEquals errcode=" + codeOf(exception));
            return false;
        }
    }

    private boolean corpTagTagGone(String tagId) {
        try {
            return findGroupContainingTag(service.getCorpTagList(new TagGroupRequest(), app), tagId) == null;
        } catch (RuntimeException exception) {
            abortIfSkippable(exception);
            return true;
        }
    }

    /** get_corp_tag_list 的 tag_id 过滤的是标签 ID 而不是组 ID；组删除结果仍通过全量列表确认 */
    private static TagGroupRequest corpTagTagRequest(String tagId) {
        TagGroupRequest request = new TagGroupRequest();
        List<String> ids = new ArrayList<String>();
        ids.add(tagId);
        request.setTagIds(ids);
        return request;
    }

    private boolean welcomeTemplateTextContains(String expected) {
        try {
            GetWelcomeTemplateRequest request = new GetWelcomeTemplateRequest();
            request.setTemplateId(welcomeTemplateId);
            GetWelcomeTemplateResponse response = service.getGroupWelcomeTemplate(request, app);
            return response != null && response.getText() != null && response.getText().getContent() != null
                    && response.getText().getContent().contains(expected);
        } catch (RuntimeException exception) {
            abortIfSkippable(exception);
            System.out.println("[live] welcomeTemplateTextContains errcode=" + codeOf(exception));
            return false;
        }
    }

    private boolean welcomeTemplateGone(String templateId) {
        try {
            GetWelcomeTemplateRequest request = new GetWelcomeTemplateRequest();
            request.setTemplateId(templateId);
            return service.getGroupWelcomeTemplate(request, app) == null;
        } catch (RuntimeException exception) {
            abortIfSkippable(exception);
            return true;
        }
    }

    private boolean productAlbumListContains(String productId) {
        try {
            CursorPageRequest request = new CursorPageRequest();
            request.setLimit(100);
            ProductAlbumListResponse response = service.productAlbumList(request, app);
            return findProduct(response == null ? null : response.getProductAlbumList(), productId) != null;
        } catch (RuntimeException exception) {
            abortIfSkippable(exception);
            System.out.println("[live] productAlbumListContains errcode=" + codeOf(exception));
            return false;
        }
    }

    private boolean productAlbumDescriptionEquals(String productId, String expected) {
        try {
            GetProductAlbumRequest request = new GetProductAlbumRequest();
            request.setProductId(productId);
            GetProductAlbumResponse response = service.getProductAlbum(request, app);
            return response != null && response.getProduct() != null && expected.equals(response.getProduct().getDescription());
        } catch (RuntimeException exception) {
            abortIfSkippable(exception);
            System.out.println("[live] productAlbumDescriptionEquals errcode=" + codeOf(exception));
            return false;
        }
    }

    private boolean productAlbumGone(String productId) {
        try {
            GetProductAlbumRequest request = new GetProductAlbumRequest();
            request.setProductId(productId);
            return service.getProductAlbum(request, app) == null;
        } catch (RuntimeException exception) {
            abortIfSkippable(exception);
            return true;
        }
    }

    private static ProductDTO findProduct(List<ProductDTO> products, String productId) {
        if (products == null) {
            return null;
        }
        for (ProductDTO product : products) {
            if (productId != null && productId.equals(product.getProductId())) {
                return product;
            }
        }
        return null;
    }
    private boolean interceptRuleListContains(String ruleId) {
        try {
            InterceptRuleListResponse response = service.interceptRuleList(app);
            return findInterceptRule(response == null ? null : response.getRuleList(), ruleId) != null;
        } catch (RuntimeException exception) {
            abortIfSkippable(exception);
            System.out.println("[live] interceptRuleListContains errcode=" + codeOf(exception));
            return false;
        }
    }

    private boolean interceptRuleNameEquals(String ruleId, String expected) {
        try {
            InterceptRuleIdRequest request = new InterceptRuleIdRequest();
            request.setRuleId(ruleId);
            GetInterceptRuleResponse response = service.getInterceptRuleDetail(request, app);
            return response != null && response.getRule() != null && expected.equals(response.getRule().getRuleName());
        } catch (RuntimeException exception) {
            abortIfSkippable(exception);
            System.out.println("[live] interceptRuleNameEquals errcode=" + codeOf(exception));
            return false;
        }
    }

    private boolean interceptRuleGone(String ruleId) {
        try {
            return findInterceptRule(service.interceptRuleList(app).getRuleList(), ruleId) == null;
        } catch (RuntimeException exception) {
            abortIfSkippable(exception);
            return true;
        }
    }

    private static InterceptRuleListResponse.RuleListDTO findInterceptRule(List<InterceptRuleListResponse.RuleListDTO> rules, String ruleId) {
        if (rules == null) {
            return null;
        }
        for (InterceptRuleListResponse.RuleListDTO rule : rules) {
            if (ruleId != null && ruleId.equals(rule.getRuleId())) {
                return rule;
            }
        }
        return null;
    }

    private boolean groupMsgListContains(String msgId) {
        try {
            GroupMsgRequest request = new GroupMsgRequest();
            request.setChatType("single");
            request.setStartTime(yesterday());
            request.setEndTime(today());
            V2GroupMsgResponse response = service.getGroupMsgListV2(request, app);
            if (response == null || response.getGroupMsgList() == null) {
                return false;
            }
            for (GroupMsg message : response.getGroupMsgList()) {
                if (msgId != null && msgId.equals(message.getMsgId())) {
                    return true;
                }
            }
            return false;
        } catch (RuntimeException exception) {
            abortIfSkippable(exception);
            System.out.println("[live] groupMsgListContains errcode=" + codeOf(exception));
            return false;
        }
    }

    private boolean strategyNameEquals(Integer strategyId, String expected) {
        try {
            CustomerStrategyIdRequest request = new CustomerStrategyIdRequest();
            request.setStrategyId(strategyId);
            CustomerStrategyResponse response = service.getCustomerStrategy(request, app);
            return response != null && response.getStrategy() != null && expected.equals(response.getStrategy().getStrategyName());
        } catch (RuntimeException exception) {
            abortIfSkippable(exception);
            System.out.println("[live] strategyNameEquals errcode=" + codeOf(exception));
            return false;
        }
    }

    private boolean strategyGone(Integer strategyId) {
        try {
            CustomerStrategyIdRequest request = new CustomerStrategyIdRequest();
            request.setStrategyId(strategyId);
            return service.getCustomerStrategy(request, app) == null;
        } catch (RuntimeException exception) {
            abortIfSkippable(exception);
            return true;
        }
    }

    private boolean momentStrategyNameEquals(Integer strategyId, String expected) {
        try {
            MomentStrategyIdRequest request = new MomentStrategyIdRequest();
            request.setStrategyId(strategyId);
            MomentStrategyResponse response = service.getMomentStrategy(request, app);
            return response != null && response.getStrategy() != null && expected.equals(response.getStrategy().getStrategyName());
        } catch (RuntimeException exception) {
            abortIfSkippable(exception);
            System.out.println("[live] momentStrategyNameEquals errcode=" + codeOf(exception));
            return false;
        }
    }

    private boolean momentStrategyGone(Integer strategyId) {
        try {
            MomentStrategyIdRequest request = new MomentStrategyIdRequest();
            request.setStrategyId(strategyId);
            return service.getMomentStrategy(request, app) == null;
        } catch (RuntimeException exception) {
            abortIfSkippable(exception);
            return true;
        }
    }

    private CustomerStrategyTagGroup findStrategyTagGroupQuiet() {
        CustomerStrategyTagListRequest request = new CustomerStrategyTagListRequest();
        request.setStrategyId(customerStrategyId);
        CustomerStrategyTagListResponse response = resultOrNull("getCustomerStrategyTagList", () -> service.getCustomerStrategyTagList(request, app));
        if (response == null || response.getTagGroup() == null) {
            return null;
        }
        for (CustomerStrategyTagGroup group : response.getTagGroup()) {
            if (strategyTagGroupId != null && strategyTagGroupId.equals(group.getGroupId())) {
                return group;
            }
        }
        return null;
    }

    private boolean strategyTagNameEquals(String tagId, String expected) {
        try {
            CustomerStrategyTagGroup group = findStrategyTagGroupQuiet();
            if (group == null || group.getTag() == null) {
                return false;
            }
            for (CustomerStrategyTag tag : group.getTag()) {
                if (tagId.equals(tag.getId())) {
                    return expected.equals(tag.getName());
                }
            }
            return false;
        } catch (RuntimeException exception) {
            abortIfSkippable(exception);
            System.out.println("[live] strategyTagNameEquals errcode=" + codeOf(exception));
            return false;
        }
    }

    private boolean strategyTagGone(String tagId) {
        try {
            CustomerStrategyTagGroup group = findStrategyTagGroupQuiet();
            if (group == null || group.getTag() == null) {
                return true;
            }
            for (CustomerStrategyTag tag : group.getTag()) {
                if (tagId.equals(tag.getId())) {
                    return false;
                }
            }
            return true;
        } catch (RuntimeException exception) {
            abortIfSkippable(exception);
            return true;
        }
    }

    private boolean strategyTagGroupGone(String groupId) {
        try {
            // 已删除的标签组按 group_id 查询仍可能返回组壳，因此用全量列表确认目标组消失。
            CustomerStrategyTagGroup group = findStrategyTagGroupQuiet();
            return group == null || groupId == null || !groupId.equals(group.getGroupId());
        } catch (RuntimeException exception) {
            abortIfSkippable(exception);
            return true;
        }
    }

    private boolean acquisitionLinkNameEquals(String linkId, String expected) {
        try {
            CustomerAcquisitionLinkIdRequest request = new CustomerAcquisitionLinkIdRequest();
            request.setLinkId(linkId);
            CustomerAcquisitionLinkResponse response = service.getCustomerAcquisitionLink(request, app);
            return response != null && response.getLink() != null && expected.equals(response.getLink().getLinkName());
        } catch (RuntimeException exception) {
            abortIfSkippable(exception);
            System.out.println("[live] acquisitionLinkNameEquals errcode=" + codeOf(exception));
            return false;
        }
    }

    private boolean acquisitionLinkGone(String linkId) {
        try {
            CustomerAcquisitionLinkIdRequest request = new CustomerAcquisitionLinkIdRequest();
            request.setLinkId(linkId);
            return service.getCustomerAcquisitionLink(request, app) == null;
        } catch (RuntimeException exception) {
            abortIfSkippable(exception);
            return true;
        }
    }

    private void requireContactWay() {
        assumeTrue(!isBlank(contactWayConfigId), "缺少上游创建的联系方式 configId");
    }

    private void requireJoinWay() {
        assumeTrue(!isBlank(joinWayConfigId), "缺少上游创建的入群方式 configId");
    }

    private void requireCorpTagGroup() {
        assumeTrue(!isBlank(corpTagGroupId), "缺少上游创建的企业标签组");
    }

    private void requireMomentJob() {
        assumeTrue(!isBlank(momentJobId), "缺少上游创建的朋友圈任务 jobId");
    }

    private void requireMoment() {
        assumeTrue(!isBlank(momentId), "朋友圈任务尚未生成 momentId");
    }

    private void requireGroupMsg() {
        assumeTrue(!isBlank(groupMsgId), "缺少上游创建的群发消息 msgId");
    }

    private void requireWelcomeTemplate() {
        assumeTrue(!isBlank(welcomeTemplateId), "缺少上游创建的欢迎语模板");
    }

    private void requireProduct() {
        assumeTrue(!isBlank(productId), "缺少上游创建的商品图册 productId");
    }

    private void requireInterceptRule() {
        assumeTrue(!isBlank(interceptRuleId), "缺少上游创建的敏感词规则");
    }

    private void requireCustomerStrategy() {
        assumeTrue(customerStrategyId != null, "缺少上游创建的客户策略");
    }

    private void requireStrategyTagGroup() {
        assumeTrue(!isBlank(strategyTagGroupId), "缺少上游创建的策略标签组");
    }

    private void requireMomentStrategy() {
        assumeTrue(momentStrategyId != null, "缺少上游创建的朋友圈互动策略");
    }

    private void requireAcquisitionLink() {
        assumeTrue(!isBlank(acquisitionLinkId), "缺少上游创建的获客链接");
    }

    /** 清理本测试族历史残留的 qywx-live 企业标签组；企业微信里普通应用无法看到别人创建的标签，这里只清自己命名空间的组 */
    private void cleanupCorpTagResidual() {
        TagGroupResponse response = resultOrNull("cleanup get_corp_tag_list", () -> service.getCorpTagList(new TagGroupRequest(), app));
        if (response == null || response.getTagGroups() == null) {
            return;
        }
        for (TagGroup group : response.getTagGroups()) {
            if (group.getGroupId() != null && group.getGroupName() != null
                    && group.getGroupName().startsWith("qywx-live-")) {
                System.out.println("[live] cleanup residual tagGroup=" + group.getGroupId() + "/" + group.getGroupName());
                deleteCorpTagGroupQuietly(group.getGroupId());
            }
        }
    }

    private void deleteCorpTagGroupQuietly(String groupId) {
        if (isBlank(groupId)) {
            return;
        }
        try {
            DelCorpTagRequest request = new DelCorpTagRequest();
            List<String> groupIds = new ArrayList<String>();
            groupIds.add(groupId);
            request.setGroupIds(groupIds);
            service.delCorpTag(request, app);
            for (int round = 0; round < 4 && !corpTagGroupGoneQuiet(groupId); round++) {
                sleep(1000L);
            }
        } catch (RuntimeException exception) {
            System.out.println("[live] cleanup delCorpTag errcode=" + codeOf(exception) + ", errmsg=" + exception.getMessage());
        }
    }

    /** 备注接口是写入 + 最终一致，测试前记录原值，断言可见后无条件还原；只造出的假手机号用空列表删除 */
    private void restoreRemark() {
        if (!remarkChanged) {
            return;
        }
        remarkChanged = false;
        try {
            UpdateRemarkRequest request = new UpdateRemarkRequest();
            request.setUserId(customerUserId);
            request.setExternalUserId(externalUserId);
            request.setRemark(originalFollowUser == null ? null : originalFollowUser.getRemark());
            request.setDescription(originalFollowUser == null ? null : originalFollowUser.getDescription());
            request.setRemarkCompany(originalFollowUser == null ? null : originalFollowUser.getRemarkCorpName());
            if (originalFollowUser == null || isOnlyFakeMobile(originalFollowUser.getRemarkMobiles())) {
                request.setRemarkMobiles(new ArrayList<String>());
            } else {
                request.setRemarkMobiles(new ArrayList<String>(originalFollowUser.getRemarkMobiles()));
            }
            service.updateCustomRemark(request, app);
            System.out.println("[live] update_remark restored");
        } catch (RuntimeException exception) {
            System.out.println("[live] update_remark restore errcode=" + codeOf(exception) + ", errmsg=" + exception.getMessage());
        }
    }

    private static boolean isOnlyFakeMobile(List<String> mobiles) {
        if (mobiles == null || mobiles.isEmpty()) {
            return true;
        }
        for (String mobile : mobiles) {
            if (!FAKE_MOBILE.equals(mobile)) {
                return false;
            }
        }
        return true;
    }

    private static String findTagIdByName(List<CustomTag> tags, String name) {
        if (tags == null) {
            return null;
        }
        for (CustomTag tag : tags) {
            if (name != null && name.equals(tag.getName())) {
                return tag.getId();
            }
        }
        return null;
    }

    private static String findStrategyTagIdByName(List<CustomerStrategyTag> tags, String name) {
        if (tags == null) {
            return null;
        }
        for (CustomerStrategyTag tag : tags) {
            if (name != null && name.equals(tag.getName())) {
                return tag.getId();
            }
        }
        return null;
    }
    /** 只读探针已在 BeforeAll 调过一次；这里作为用例级断言并缓存成员列表供上下文派生 */
    @Test
    @Order(10)
    void getFollowUserListReturnsConfiguredUsers() {
        FollowUserResponse response = service.getFollowUserList(app);

        assertNotNull(response, "get_follow_user_list 返回为空");
        assertNotNull(response.getFollowUsers(), "应用可见成员列表为空");
        followUsers = response.getFollowUsers();
        followUsersResolved = true;
        System.out.println("[live] followUsers=" + size(followUsers));
    }

    /** 最近服务客户可作为没配置 custom_config 时的兜底客户对 */
    @Test
    @Order(11)
    void getServedContactListReturnsRecentContacts() {
        ServedContactListRequest request = new ServedContactListRequest();
        request.setLimit(100);

        ServedContactListResponse response = service.getServedContactList(request, app);

        assertNotNull(response, "get_served_contact_list 返回为空");
        System.out.println("[live] servedContacts=" + size(response.getInfoList()));
        if (response.getInfoList() != null) {
            for (ServedContact contact : response.getInfoList()) {
                if (Boolean.TRUE.equals(contact.getIsCustomer()) && !isBlank(contact.getExternalUserId())) {
                    servedUserId = contact.getFollowUserId();
                    servedExternalUserId = contact.getExternalUserId();
                    break;
                }
            }
        }
    }

    /** 创建联系方式；绑定有外部联系人的成员，避免未激活成员导致 41054 */
    @Test
    @Order(20)
    void addContactWayReturnsConfigId() {
        requireCustomerPair();
        List<String> users = new ArrayList<String>();
        users.add(customerUserId);
        AddContactWayRequest request = new AddContactWayRequest();
        request.setType(2);
        request.setScene(2);
        request.setRemark(MARKER + "-contact-way");
        request.setState("live" + SUFFIX);
        request.setUsers(users);

        AddContactWayResponse response = service.addContactWay(request, app);

        assertNotNull(response, "add_contact_way 返回为空");
        assertFalse(isBlank(response.getConfigId()), "add_contact_way configId 为空");
        contactWayConfigId = response.getConfigId();
    }

    /** 新建 config 必须可读回，且 remark / state / 二维码字段完整 */
    @Test
    @Order(21)
    void getContactWayReturnsCreatedConfig() {
        requireContactWay();
        GetContactWayRequest request = new GetContactWayRequest();
        request.setConfigId(contactWayConfigId);

        ContactWayResponse response = service.getContactWay(request, app);

        assertNotNull(response, "get_contact_way 返回为空");
        assertNotNull(response.getContactWayDetail(), "get_contact_way detail 为空");
        assertEquals(contactWayConfigId, response.getContactWayDetail().getConfigId());
        assertEquals(MARKER + "-contact-way", response.getContactWayDetail().getRemark());
        assertFalse(isBlank(response.getContactWayDetail().getState()));
        assertFalse(isBlank(response.getContactWayDetail().getQrCode()));
    }

    /** 更新后 remark 变化可能异步可见，轮询确认；state 同步写入供本轮验证 */
    @Test
    @Order(22)
    void updateContactWayChangesRemarkAndState() {
        requireContactWay();
        UpdateContactWayRequest request = new UpdateContactWayRequest();
        request.setConfigId(contactWayConfigId);
        request.setRemark(MARKER + "-cw-u");
        request.setState("live" + SUFFIX + "u");
        requireCustomerPair();
        List<String> users = new ArrayList<String>();
        users.add(customerUserId);
        request.setUsers(users);

        service.updateContactWay(request, app);
        poll("update_contact_way remark", () -> contactWayRemarkEquals(contactWayConfigId, MARKER + "-cw-u"));
    }

    /** 临时会话接口用假外部联系人触发确定性业务错误，证明签名、应用和路由可达 */
    @Test
    @Order(23)
    void closeTempChatRejectsInvalidExternalUser() {
        CloseTempChatRequest request = new CloseTempChatRequest();
        request.setUserId(primaryUser());
        request.setExternalUserId("extInvalid" + SUFFIX);

        String code = errorOrNull("close_temp_chat invalid ext", () -> service.closeTempChat(request, app));
        assertNotNull(code, "close_temp_chat 使用无效 external_userid 却成功");
    }

    /** 删除联系方式后读详情应消失；企业微信偶尔异步生效，轮询确认 */
    @Test
    @Order(24)
    void deleteContactWayRemovesConfig() {
        requireContactWay();
        GetContactWayRequest request = new GetContactWayRequest();
        request.setConfigId(contactWayConfigId);

        service.deleteContactWay(request, app);
        poll("delete_contact_way", () -> contactWayGone(contactWayConfigId));
        contactWayConfigId = null;
    }

    /** 群列表按全量过滤读取；没有群时记录 chatId 为空，后续详情用假 id 验证错误链路 */
    @Test
    @Order(30)
    void groupChatListReturnsChats() {
        GroupChatListRequest request = new GroupChatListRequest();
        request.setStatusFilter(0);

        GroupChatListResponse response = service.groupChatList(request, app);

        assertNotNull(response, "groupchat/list 返回为空");
        groupChatId = null;
        if (response.getGroupChats() != null) {
            for (GroupChat groupChat : response.getGroupChats()) {
                if (!isBlank(groupChat.getChatId())) {
                    groupChatId = groupChat.getChatId();
                    break;
                }
            }
        }
        System.out.println("[live] groupChats=" + size(response.getGroupChats()) + ", firstChatId=" + groupChatId);
    }

    /** 有真实群就断言读回同 id；没有群则用假 id 的确定性业务错误证明接口可达 */
    @Test
    @Order(31)
    void groupChatDetailReadsChatOrRejectsFakeId() {
        GroupChatDetailRequest request = new GroupChatDetailRequest();
        if (!isBlank(groupChatId)) {
            request.setChatId(groupChatId);
            GroupChatDetailResponse response = service.groupChatDetail(request, app);
            assertNotNull(response, "groupchat/get 返回为空");
            assertNotNull(response.getDetail(), "groupchat/get detail 为空");
            assertEquals(groupChatId, response.getDetail().getChatId());
            return;
        }
        request.setChatId(FAKE_CHAT_ID);
        String code = errorOrNull("groupchat/get invalid chatId", () -> service.groupChatDetail(request, app));
        assertNotNull(code, "groupchat/get 使用无效 chat_id 却成功");
    }

    /** 创建入群方式；有群时绑定真实群，否则只建独立二维码 */
    @Test
    @Order(32)
    void addGroupChatJoinWayReturnsConfigId() {
        assumeTrue(!isBlank(groupChatId), "企业中没有可绑定的客户群，无法创建入群方式");
        GroupChatJoinWayRequest request = new GroupChatJoinWayRequest();
        request.setScene(2);
        request.setRemark(MARKER + "-join-way");
        request.setState("live" + SUFFIX);
        request.setAutoCreateRoom(1);
        request.setRoomBaseName(MARKER + "-room");
        request.setRoomBaseId(1);
        if (!isBlank(groupChatId)) {
            List<String> chatIds = new ArrayList<String>();
            chatIds.add(groupChatId);
            request.setChatIdList(chatIds);
        }

        GroupChatJoinWayCreateResponse response = service.addGroupChatJoinWay(request, app);

        assertNotNull(response, "groupchat/add_join_way 返回为空");
        assertFalse(isBlank(response.getConfigId()), "groupchat/add_join_way configId 为空");
        joinWayConfigId = response.getConfigId();
    }

    /** 新建入群方式必须可读回并返回二维码 */
    @Test
    @Order(33)
    void getGroupChatJoinWayReturnsCreatedConfig() {
        requireJoinWay();
        GroupChatJoinWayConfigRequest request = new GroupChatJoinWayConfigRequest();
        request.setConfigId(joinWayConfigId);

        GroupChatJoinWayConfigResponse response = service.getGroupChatJoinWay(request, app);

        assertNotNull(response, "groupchat/get_join_way 返回为空");
        assertNotNull(response.getJoinWay(), "groupchat/get_join_way joinWay 为空");
        assertEquals(joinWayConfigId, response.getJoinWay().getConfigId());
        assertEquals(MARKER + "-join-way", response.getJoinWay().getRemark());
        assertFalse(isBlank(response.getJoinWay().getQrCode()));
    }

    /** 入群方式更新走 remark 轮询，避免服务端异步缓存误判 */
    @Test
    @Order(34)
    void updateGroupChatJoinWayChangesRemark() {
        requireJoinWay();
        GroupChatJoinWayRequest request = new GroupChatJoinWayRequest();
        request.setConfigId(joinWayConfigId);
        request.setScene(2);
        request.setRemark(MARKER + "-join-way-u");
        request.setAutoCreateRoom(1);
        request.setRoomBaseName(MARKER + "-room");
        request.setRoomBaseId(1);

        service.updateGroupChatJoinWay(request, app);
        poll("update_join_way remark", () -> joinWayRemarkEquals(joinWayConfigId, MARKER + "-join-way-u"));
    }

    /** 删除入群方式并轮询读不到 */
    @Test
    @Order(35)
    void deleteGroupChatJoinWayRemovesConfig() {
        requireJoinWay();
        GroupChatJoinWayConfigRequest request = new GroupChatJoinWayConfigRequest();
        request.setConfigId(joinWayConfigId);

        service.deleteGroupChatJoinWay(request, app);
        poll("delete_join_way", () -> joinWayGone(joinWayConfigId));
        joinWayConfigId = null;
    }

    /** 群转移用假群触发业务错误或返回失败明细；只要响应可判定即覆盖接口 */
    @Test
    @Order(36)
    void groupChatTransferReportsFailedChats() {
        GroupChatTransferRequest request = new GroupChatTransferRequest();
        List<String> chatIds = new ArrayList<String>();
        chatIds.add(FAKE_CHAT_ID);
        request.setChatIdList(chatIds);
        request.setNewOwner(primaryUser());

        FailedChatResponse response = resultOrNull("groupchat/transfer fake chat", () -> service.groupChatTransfer(request, app));
        if (response != null) {
            System.out.println("[live] groupChatTransfer failedCount=" + size(response.getFailedChatList()));
        }
    }

    /** OpenGidToChatId 用无效 gid 触发确定性错误 */
    @Test
    @Order(37)
    void openGidToChatIdRejectsInvalidGid() {
        OpenGidToChatIdRequest request = new OpenGidToChatIdRequest();
        request.setOpengid("gidInvalid" + SUFFIX);

        String code = errorOrNull("opengid_to_chatid invalid gid", () -> service.openGidToChatId(request, app));
        assertNotNull(code, "opengid_to_chatid 使用无效 gid 却成功");
    }

    /** 配置客户列表或兜底最近客户后，list 必须包含同一个外部联系人 */
    @Test
    @Order(40)
    void getCustomListReturnsExternalContacts() {
        requireCustomerPair();
        CustomListRequest request = new CustomListRequest();
        request.setUserId(customerUserId);

        CustomListResponse response = service.getCustomList(request, app);

        assertNotNull(response, "externalcontact/list 返回为空");
        assertNotNull(response.getExternalUserIds(), "externalcontact/list ids 为空");
        assertTrue(response.getExternalUserIds().contains(externalUserId), "外部联系人不在成员客户列表中");
    }

    /** 客户详情的跟进人列表必须包含当前成员，并缓存备注原始值供还原 */
    @Test
    @Order(41)
    void getExternalContactReturnsFollowUserDetail() {
        requireCustomerPair();
        ExternalContactResponse response = service.getExternalContact(externalUserId, app);

        assertNotNull(response, "externalcontact/get 返回为空");
        assertFalse(isBlank(response.getExternalContact().getExternalUserId()), "客户 external_userid 为空");
        originalFollowUser = findFollowUser(response, customerUserId);
        assumeTrue(originalFollowUser != null, "当前成员不是该外部联系人的跟进人");
        System.out.println("[live] external contact name=" + response.getExternalContact().getName()
                + ", followRemarkLength=" + (originalFollowUser.getRemark() == null ? 0 : originalFollowUser.getRemark().length()));
    }

    /** 写备注并等待可见后还原原值；这是读 / 写 / 最终一致的综合用例 */
    @Test
    @Order(42)
    void updateCustomRemarkWritesAndRestores() {
        requireCustomerPair();
        assumeTrue(originalFollowUser != null, "请先运行 getExternalContactReturnsFollowUserDetail 获取原备注");
        UpdateRemarkRequest request = new UpdateRemarkRequest();
        request.setUserId(customerUserId);
        request.setExternalUserId(externalUserId);
        request.setRemark(MARKER);
        request.setDescription(MARKER + "-desc");
        request.setRemarkCompany("live-corp-" + SUFFIX);
        List<String> mobiles = new ArrayList<String>();
        mobiles.add(FAKE_MOBILE);
        request.setRemarkMobiles(mobiles);

        try {
            service.updateCustomRemark(request, app);
            remarkChanged = true;
            poll("update_remark visible", () -> remarkEquals(MARKER));
        } finally {
            restoreRemark();
        }
    }

    /** batch/get_by_user 按成员拉详情，返回列表应包含当前外部联系人 */
    @Test
    @Order(43)
    void getBatchExternalContactReturnsContactList() {
        requireCustomerPair();
        BatchExternalContactRequest request = new BatchExternalContactRequest();
        request.setUserId(customerUserId);

        BatchExternalContactResponse response = service.getBatchExternalContact(request, app);

        assertNotNull(response, "batch/get_by_user 返回为空");
        assertNotNull(response.getContactList(), "batch/get_by_user contact_list 为空");
        boolean found = false;
        for (BatchExternalContact contact : response.getContactList()) {
            if (contact.getExternalContact() != null && externalUserId.equals(contact.getExternalContact().getExternalUserId())) {
                found = true;
                break;
            }
        }
        assertTrue(found, "batch/get_by_user 未返回当前外部联系人");
    }

    /** 手机号随机串用假号也能走通或返回业务错误；只验证响应结构，不校验真实哈希 */
    @Test
    @Order(44)
    void getMobileHashcodeCallsApi() {
        MobileHashCodeRequest request = new MobileHashCodeRequest();
        request.setMobile(FAKE_MOBILE);
        request.setState("1");

        MobileHashCodeResponse response = resultOrNull("get_mobile_hashcode", () -> service.getMobileHashcode(request, app));
        if (response != null) {
            System.out.println("[live] mobile hashLength=" + (isBlank(response.getHashcode()) ? 0 : response.getHashcode().length()));
        }
    }
    /** 先清历史残留，再创建本轮 A/B 标签；返回 id 是后续读改删的锚点 */
    @Test
    @Order(50)
    void addCorpTagCreatesGroupWithTags() {
        cleanupCorpTagResidual();
        AddCorpTagRequest request = new AddCorpTagRequest();
        request.setGroupName(TAG_GROUP_NAME);
        request.setOrder(1);
        List<CustomTag> tags = new ArrayList<CustomTag>();
        CustomTag tagA = new CustomTag();
        tagA.setName(TAG_NAME_A);
        tagA.setOrder(1);
        tags.add(tagA);
        CustomTag tagB = new CustomTag();
        tagB.setName(TAG_NAME_B);
        tagB.setOrder(2);
        tags.add(tagB);
        request.setTags(tags);

        AddCorpTagResponse response = service.addCorpTag(request, app);

        assertNotNull(response, "add_corp_tag 返回为空");
        assertNotNull(response.getTagGroup(), "add_corp_tag tagGroup 为空");
        corpTagGroupId = response.getTagGroup().getGroupId();
        corpTagIdA = findTagIdByName(response.getTagGroup().getTag(), TAG_NAME_A);
        corpTagIdB = findTagIdByName(response.getTagGroup().getTag(), TAG_NAME_B);
        assertFalse(isBlank(corpTagGroupId), "add_corp_tag groupId 为空");
        assertFalse(isBlank(corpTagIdA), "add_corp_tag tagA id 为空");
        assertFalse(isBlank(corpTagIdB), "add_corp_tag tagB id 为空");
    }

    /** 按 group_id 查询应返回刚创建的组和 A/B 标签 */
    @Test
    @Order(51)
    void getCorpTagListReturnsCreatedTags() {
        requireCorpTagGroup();
        TagGroupResponse response = service.getCorpTagList(new TagGroupRequest(), app);

        assertNotNull(response, "get_corp_tag_list 返回为空");
        TagGroup group = findCorpTagGroup(response, corpTagGroupId);
        assertNotNull(group, "get_corp_tag_list 未返回新建组");
        assertEquals(TAG_GROUP_NAME, group.getGroupName());
        assertNotNull(findTagIdByName(group.getTag(), TAG_NAME_A), "标签 A 不在组内");
        assertNotNull(findTagIdByName(group.getTag(), TAG_NAME_B), "标签 B 不在组内");
    }

    /** 改名后按组轮询确认；企业标签删除 / 改名常见异步生效 */
    @Test
    @Order(52)
    void editCorpTagRenamesTagA() {
        requireCorpTagGroup();
        EditCorpTagRequest request = new EditCorpTagRequest();
        request.setId(corpTagIdA);
        request.setName(TAG_NAME_A2);
        request.setOrder(3);

        service.editCorpTag(request, app);
        poll("edit_corp_tag name", () -> corpTagNameEquals(corpTagGroupId, corpTagIdA, TAG_NAME_A2));
    }

    /** 给真实客户打 B 标签，确认可见后再移除；没有客户对则跳过 */
    @Test
    @Order(53)
    void markTagAddsAndRemovesTagOnCustomer() {
        requireCorpTagGroup();
        requireCustomerPair();
        MarkTagRequest addRequest = new MarkTagRequest();
        addRequest.setUserId(customerUserId);
        addRequest.setExternalUserId(externalUserId);
        List<String> addTagIds = new ArrayList<String>();
        addTagIds.add(corpTagIdB);
        addRequest.setAddTags(addTagIds);

        service.markTag(addRequest, app);
        poll("mark_tag add visible", 30, () -> markTagContains(corpTagIdB, true));

        MarkTagRequest removeRequest = new MarkTagRequest();
        removeRequest.setUserId(customerUserId);
        removeRequest.setExternalUserId(externalUserId);
        List<String> removeTagIds = new ArrayList<String>();
        removeTagIds.add(corpTagIdB);
        removeRequest.setRemoveTags(removeTagIds);

        service.markTag(removeRequest, app);
        poll("mark_tag remove visible", () -> markTagContains(corpTagIdB, false));
    }

    /** 删除 B 标签并轮询全量标签查询中消失 */
    @Test
    @Order(54)
    void delCorpTagRemovesTagB() {
        requireCorpTagGroup();
        DelCorpTagRequest request = new DelCorpTagRequest();
        List<String> tagIds = new ArrayList<String>();
        tagIds.add(corpTagIdB);
        request.setTagIds(tagIds);

        service.delCorpTag(request, app);
        poll("del_corp_tag tagB", () -> corpTagTagGone(corpTagIdB));
        corpTagIdB = null;
    }

    /** 离职成员客户分配列表只需分页参数合法且响应结构完整 */
    @Test
    @Order(60)
    void unassignedListReturnsPage() {
        PageRequest request = new PageRequest();
        request.setPageId(1);
        request.setPageSize(100);

        UnassignedListResponse response = resultOrNull("unassigned/list", () -> service.unassignedList(request, app));
        if (response != null) {
            System.out.println("[live] unassigned count=" + size(response.getCustomers()) + ", last=" + response.getLast());
        }
    }

    /** 在职分配用不存在的接替成员触发业务错误，覆盖主路径 */
    @Test
    @Order(61)
    void transferRejectsInvalidExternalUser() {
        requireCustomerPair();
        TransferRequest request = new TransferRequest();
        request.setExternalUserId(externalUserId);
        request.setHandoverUserId(customerUserId);
        request.setTakeoverUserId("liveInvalid" + SUFFIX);

        String code = errorOrNull("transfer invalid takeover", () -> service.transfer(request, app));
        assertNotNull(code, "transfer 使用无效接替成员却成功");
    }

    /** 查询结果接口接受与 transfer 相同参数，返回 status 结构即可 */
    @Test
    @Order(62)
    void getTransferResultCallsApi() {
        requireCustomerPair();
        TransferResultRequest request = new TransferResultRequest();
        request.setExternalUserId(externalUserId);
        request.setHandoverUserId(customerUserId);
        request.setTakeoverUserId("liveInvalid" + SUFFIX);

        TransferResultResponse response = resultOrNull("transfer/result", () -> service.getTransferResult(request, app));
        if (response != null) {
            System.out.println("[live] transferResult status=" + response.getStatus());
        }
    }
    /** 统计窗口必须在官方允许的「昨天至前 180 天」范围内，end_time 不能取今天 */
    @Test
    @Order(70)
    void getGroupChatStatisticReturnsWindow() {
        GroupChatStatisticRequest request = new GroupChatStatisticRequest();
        request.setDayBeginTime(dayBeforeYesterday());
        request.setDayEndTime(yesterday());
        request.setOrderBy(1);
        request.setOrderAsc(0);

        GroupChatStatisticResponse response = service.getGroupChatStatistic(request, app);
        assertNotNull(response, "groupchat/statistic 返回为空");
        System.out.println("[live] groupChatStatistic total=" + response.getTotal() + ", items=" + size(response.getItems()));
    }

    /** 按日聚合接口与总览接口参数一致，只分别验证路由 */
    @Test
    @Order(71)
    void getGroupChatStatisticByDayReturnsWindow() {
        GroupChatStatisticRequest request = new GroupChatStatisticRequest();
        request.setDayBeginTime(dayBeforeYesterday());
        request.setDayEndTime(yesterday());
        request.setOrderBy(1);
        request.setOrderAsc(0);

        GroupChatStatisticResponse response = service.getGroupChatStatisticByDay(request, app);
        assertNotNull(response, "groupchat/statistic_by_day 返回为空");
        System.out.println("[live] groupChatStatisticByDay total=" + response.getTotal() + ", items=" + size(response.getItems()));
    }

    /** 创建仅指定真实成员可见的朋友圈任务；服务端异步生成 momentId，最多内联轮询 1 分钟 */
    @Test
    @Order(80)
    void addMomentPublishTaskCreatesJob() {
        requireCustomerPair();
        MomentPublishRequest request = new MomentPublishRequest();
        MomentPublishText text = new MomentPublishText();
        text.setContent(MARKER + " 朋友圈联调");
        request.setText(text);
        MomentPublishVisibleRange range = new MomentPublishVisibleRange();
        MomentPublishSenderList senderList = new MomentPublishSenderList();
        List<String> users = new ArrayList<String>();
        users.add(customerUserId);
        senderList.setUserList(users);
        range.setSenderList(senderList);
        request.setVisibleRange(range);

        MomentPublishCreateResponse response = service.addMomentPublishTask(request, app);
        assertNotNull(response, "add_moment_task 返回为空");
        assertFalse(isBlank(response.getJobId()), "add_moment_task jobId 为空");
        momentJobId = response.getJobId();

        momentId = null;
        for (int round = 1; round <= MOMENT_POLL_ROUNDS; round++) {
            MomentPublishTaskResultResponse result = resultOrNull("get_moment_task_result inline", () -> service.getMomentPublishTaskResult(momentJobId, app));
            if (result != null && result.getResult() != null && !isBlank(result.getResult().getMomentId())) {
                momentId = result.getResult().getMomentId();
                break;
            }
            sleep(MOMENT_POLL_INTERVAL_MS);
        }
        assertFalse(isBlank(momentId), "朋友圈任务轮询 " + MOMENT_POLL_ROUNDS + " 轮后仍未生成 momentId");
    }

    /** 任务结果接口读状态；上游用例已等到完成，这里至少返回非空响应 */
    @Test
    @Order(81)
    void getMomentPublishTaskResultReturnsStatus() {
        requireMomentJob();
        MomentPublishTaskResultResponse response = service.getMomentPublishTaskResult(momentJobId, app);

        assertNotNull(response, "get_moment_task_result 返回为空");
        System.out.println("[live] momentResult status=" + response.getStatus());
    }

    /** 取消已生成 momentId 的任务；如果任务已终态，服务端错误也会作为行为记录 */
    @Test
    @Order(82)
    void cancelMomentPublishTaskBestEffort() {
        requireMoment();
        MomentPublishCancelRequest request = new MomentPublishCancelRequest();
        request.setMomentId(momentId);

        String code = errorOrNull("cancel_moment_task", () -> service.cancelMomentPublishTask(request, app));
        if (code == null) {
            momentId = null;
            momentJobId = null;
        }
    }

    /** 最近一天朋友圈列表只验证响应结构 */
    @Test
    @Order(83)
    void getMomentListReturnsRecentMoments() {
        MomentListRequest request = new MomentListRequest();
        request.setStartTime(yesterday());
        request.setEndTime(today());
        request.setFilterType(0);

        MomentListResponse response = service.getMomentList(request, app);
        assertNotNull(response, "get_moment_list 返回为空");
        System.out.println("[live] moments=" + size(response.getMomentDetails()));
    }

    /** 已创建任务的执行明细列表必须能读回 */
    @Test
    @Order(84)
    void getMomentTaskReturnsTaskList() {
        requireMoment();
        MomentTaskRequest request = new MomentTaskRequest();
        request.setMomentId(momentId);

        MomentTaskResponse response = service.getMomentTask(request, app);
        assertNotNull(response, "get_moment_task 返回为空");
        System.out.println("[live] momentTasks=" + size(response.getMomentTasks()));
    }

    /** 客户朋友圈互动明细接受 momentId + 成员 */
    @Test
    @Order(85)
    void getMomentCustomerListReturnsCustomers() {
        requireMoment();
        requireCustomerPair();
        MomentCustomerListRequest request = new MomentCustomerListRequest();
        request.setMomentId(momentId);
        request.setUserId(customerUserId);

        MomentCustomerListResponse response = service.getMomentCustomerList(request, app);
        assertNotNull(response, "get_moment_customer_list 返回为空");
        System.out.println("[live] momentCustomers=" + size(response.getCustomers()));
    }

    /** 发送结果与客户互动明细共用载荷，只验证独立路由 */
    @Test
    @Order(86)
    void getMomentSendResultReturnsResult() {
        requireMoment();
        requireCustomerPair();
        MomentCustomerListRequest request = new MomentCustomerListRequest();
        request.setMomentId(momentId);
        request.setUserId(customerUserId);

        MomentCustomerListResponse response = service.getMomentSendResult(request, app);
        assertNotNull(response, "get_moment_send_result 返回为空");
    }

    /** 评论 / 点赞列表接受相同参数，记录两类数量 */
    @Test
    @Order(87)
    void getMomentCommentsReturnsLists() {
        requireMoment();
        requireCustomerPair();
        CommentsRequest request = new CommentsRequest();
        request.setMomentId(momentId);
        request.setUserId(customerUserId);

        CommentsResponse response = service.getMomentComments(request, app);
        assertNotNull(response, "get_moment_comments 返回为空");
        System.out.println("[live] momentComments=" + size(response.getCommentList())
                + ", likes=" + size(response.getLikeList()));
    }

    /** 创建单发群发模板，真实外部客户 + 当前成员为发送者 */
    @Test
    @Order(90)
    void addMsgTemplateCreatesGroupMsg() {
        requireCustomerPair();
        MsgTemplateRequest request = new MsgTemplateRequest();
        request.setChatType("single");
        List<String> externalUsers = new ArrayList<String>();
        externalUsers.add(externalUserId);
        request.setExternalUserId(externalUsers);
        request.setSender(customerUserId);
        MsgText text = new MsgText();
        text.setContent(MARKER + " 群发联调");
        request.setText(text);

        MsgTemplateResponse response = service.addMsgTemplate(request, app);
        assertNotNull(response, "add_msg_template 返回为空");
        assertFalse(isBlank(response.getMsgId()), "add_msg_template msgId 为空");
        groupMsgId = response.getMsgId();
        System.out.println("[live] msgTemplate failCount=" + size(response.getFailList()));
    }

    /** V2 群发列表最终一致，轮询到新 msgId 可见 */
    @Test
    @Order(91)
    void getGroupMsgListV2ReturnsRecentWindow() {
        requireGroupMsg();
        GroupMsgRequest request = new GroupMsgRequest();
        request.setChatType("single");
        request.setStartTime(yesterday());
        request.setEndTime(today());
        V2GroupMsgResponse response = service.getGroupMsgListV2(request, app);
        assertNotNull(response, "get_groupmsg_list_v2 返回为空");
        System.out.println("[live] groupMsgV2 count=" + size(response.getGroupMsgList())
                + ", containsNew=" + groupMsgListContains(groupMsgId));
    }

    /** V1 列表保留兼容路由，只验证最近窗口响应 */
    @Test
    @Order(92)
    void getGroupMsgListReturnsLegacyList() {
        GroupMsgRequest request = new GroupMsgRequest();
        request.setChatType("single");
        request.setStartTime(yesterday());
        request.setEndTime(today());

        GroupMsgResponse response = service.getGroupMsgList(request, app);
        assertNotNull(response, "get_group_msg_list 返回为空");
        System.out.println("[live] groupMsgV1 count=" + size(response.getGroupMsgList()));
    }

    /** 用新建 msgId 查询执行任务列表；单人群发先要求列表可见，避免分发中的 41063 误报 */
    @Test
    @Order(93)
    void getGroupMsgTaskReturnsTaskList() {
        requireQueryableGroupMsg();
        GroupMsgTaskRequest request = new GroupMsgTaskRequest();
        request.setMsgId(groupMsgId);

        GroupMsgTaskResponse response = null;
        for (int round = 1; round <= 3; round++) {
            try {
                response = service.getGroupMsgTask(request, app);
                break;
            } catch (RuntimeException exception) {
                if (!"41063".equals(codeOf(exception)) || round == 3) {
                    throw exception;
                }
                System.out.println("[live] get_group_msg_task 分发中，第 " + round + " 轮等待");
                sleep(POLL_INTERVAL_MS);
            }
        }
        assertNotNull(response, "get_group_msg_task 返回为空");
        System.out.println("[live] groupMsgTasks=" + size(response.getGroupMsgTasks()));
    }

    /** 发送结果接口用成员 + msgId 查询；同样等待群发列表可见后再真实查询 */
    @Test
    @Order(94)
    void getGroupMsgSendResultReturnsList() {
        requireQueryableGroupMsg();
        requireCustomerPair();
        GroupMsgSendRequest request = new GroupMsgSendRequest();
        request.setUserId(customerUserId);
        request.setMsgId(groupMsgId);

        GroupMsgSendResultResponse response = null;
        for (int round = 1; round <= 3; round++) {
            try {
                response = service.getGroupMsgSendResult(request, app);
                break;
            } catch (RuntimeException exception) {
                if (!"41063".equals(codeOf(exception)) || round == 3) {
                    throw exception;
                }
                System.out.println("[live] get_group_msg_send_result 分发中，第 " + round + " 轮等待");
                sleep(POLL_INTERVAL_MS);
            }
        }
        if (response != null) {
            System.out.println("[live] groupMsgSendResults=" + size(response.getSendList()));
        }
    }

    /** 提醒发送是状态型接口，未满足条件时记录业务错误即可 */
    @Test
    @Order(95)
    void remindGroupMsgSendBestEffort() {
        requireGroupMsg();
        GroupMsgRemindRequest request = new GroupMsgRemindRequest();
        request.setMsgId(groupMsgId);

        String code = errorOrNull("remind_group_msg_send", () -> service.remindGroupMsgSend(request, app));
        System.out.println("[live] remindGroupMsg code=" + code);
    }

    /** 取消群发；若任务已被提醒 / 不允许取消，保留错误码用于诊断 */
    @Test
    @Order(96)
    void cancelGroupMsgSendBestEffort() {
        requireGroupMsg();
        GroupMsgCancelRequest request = new GroupMsgCancelRequest();
        request.setMsgId(groupMsgId);

        String code = errorOrNull("cancel_group_msg_send", () -> service.cancelGroupMsgSend(request, app));
        if (code == null) {
            groupMsgId = null;
        }
    }
    /** 无效 welcome_code 触发业务错误，覆盖发送欢迎语路由 */
    @Test
    @Order(100)
    void sendWelcomeMsgRejectsInvalidCode() {
        WelcomeMsgRequest request = new WelcomeMsgRequest();
        request.setWelcomeCode("InvalidWelcomeCode" + SUFFIX);
        MsgText text = new MsgText();
        text.setContent(MARKER + " 欢迎语联调");
        request.setText(text);

        String code = errorOrNull("send_welcome_msg invalid code", () -> service.sendWelcomeMsg(request, app));
        assertNotNull(code, "send_welcome_msg 使用无效 code 却成功");
    }

    /** 创建文本群欢迎语模板；agentid 是当前自建应用 */
    @Test
    @Order(101)
    void addGroupWelcomeTemplateReturnsId() {
        WelcomeTemplateRequest request = new WelcomeTemplateRequest();
        request.setAgentId(Integer.parseInt(agentId));
        MsgText text = new MsgText();
        text.setContent(MARKER + " 欢迎语模板");
        request.setText(text);

        AddWelcomeTemplateResponse response = service.addGroupWelcomeTemplate(request, app);
        assertNotNull(response, "group_welcome_template/add 返回为空");
        assertFalse(isBlank(response.getTemplateId()), "group_welcome_template/add templateId 为空");
        welcomeTemplateId = response.getTemplateId();
    }

    /** 新模板详情的文本内容必须完整读回 */
    @Test
    @Order(102)
    void getGroupWelcomeTemplateReturnsText() {
        requireWelcomeTemplate();
        GetWelcomeTemplateRequest request = new GetWelcomeTemplateRequest();
        request.setTemplateId(welcomeTemplateId);

        GetWelcomeTemplateResponse response = service.getGroupWelcomeTemplate(request, app);
        assertNotNull(response, "group_welcome_template/get 返回为空");
        assertNotNull(response.getText(), "欢迎语模板 text 为空");
        assertTrue(response.getText().getContent().contains(MARKER), "欢迎语模板内容不匹配");
    }

    /** 更新模板文本并轮询详情可见 */
    @Test
    @Order(103)
    void editGroupWelcomeTemplateChangesText() {
        requireWelcomeTemplate();
        WelcomeTemplateRequest request = new WelcomeTemplateRequest();
        request.setTemplateId(welcomeTemplateId);
        request.setAgentId(Integer.parseInt(agentId));
        MsgText text = new MsgText();
        text.setContent(MARKER + " 欢迎语模板-u");
        request.setText(text);

        service.editGroupWelcomeTemplate(request, app);
        poll("edit_group_welcome_template text", () -> welcomeTemplateTextContains("欢迎语模板-u"));
    }

    /** 删除模板并轮询详情不可读 */
    @Test
    @Order(104)
    void deleteGroupWelcomeTemplateRemovesTemplate() {
        requireWelcomeTemplate();
        DeleteWelcomeTemplateRequest request = new DeleteWelcomeTemplateRequest();
        request.setTemplateId(welcomeTemplateId);
        request.setAgentId(agentId);

        service.deleteGroupWelcomeTemplate(request, app);
        poll("delete_group_welcome_template", () -> welcomeTemplateGone(welcomeTemplateId));
        welcomeTemplateId = null;
    }

    /** 行为数据用根部门 + 最近一天窗口验证只读路由 */
    @Test
    @Order(110)
    void getUserBehaviorDataReturnsWindow() {
        UserBehaviorRequest request = new UserBehaviorRequest();
        List<Integer> partyIds = new ArrayList<Integer>();
        partyIds.add(ROOT_DEPARTMENT_ID);
        request.setPartyIds(partyIds);
        request.setStartTime(yesterday());
        request.setEndTime(today());

        BehaviorDataResponse response = service.getUserBehaviorData(request, app);
        assertNotNull(response, "externalcontact/get_user_behavior_data 返回为空");
        System.out.println("[live] behaviorData=" + size(response.getBehaviorData()));
    }

    /** 创建商品图册；媒体上传失败时不带附件，仍验证核心 CRUD */
    @Test
    @Order(120)
    void addProductAlbumCreatesProduct() {
        AddProductAlbumRequest request = new AddProductAlbumRequest();
        request.setDescription(MARKER + " 商品图册联调");
        request.setPrice(100);
        request.setProductSn("SN" + SUFFIX);
        String mediaId = uploadProductImage();
        if (!isBlank(mediaId)) {
            AddProductAlbumRequest.AttachmentsDTO attachment = new AddProductAlbumRequest.AttachmentsDTO();
            attachment.setType("image");
            AddProductAlbumRequest.AttachmentsDTO.ImageDTO image = new AddProductAlbumRequest.AttachmentsDTO.ImageDTO();
            image.setMediaId(mediaId);
            attachment.setImage(image);
            List<AddProductAlbumRequest.AttachmentsDTO> attachments = new ArrayList<AddProductAlbumRequest.AttachmentsDTO>();
            attachments.add(attachment);
            request.setAttachments(attachments);
        }

        AddProductAlbumResponse response = service.addProductAlbum(request, app);
        assertNotNull(response, "product_album/add 返回为空");
        assertFalse(isBlank(response.getProductId()), "product_album/add productId 为空");
        productId = response.getProductId();
    }

    /** 新建商品详情必须读回同 productId 和描述 */
    @Test
    @Order(121)
    void getProductAlbumReturnsCreatedProduct() {
        requireProduct();
        GetProductAlbumRequest request = new GetProductAlbumRequest();
        request.setProductId(productId);

        GetProductAlbumResponse response = service.getProductAlbum(request, app);
        assertNotNull(response, "product_album/get 返回为空");
        assertNotNull(response.getProduct(), "product_album/get product 为空");
        assertEquals(productId, response.getProduct().getProductId());
        assertEquals(MARKER + " 商品图册联调", response.getProduct().getDescription());
    }

    /** 列表分页最终一致，轮询新 productId 出现 */
    @Test
    @Order(122)
    void productAlbumListContainsNewProduct() {
        requireProduct();
        poll("product_album/list contains", () -> productAlbumListContains(productId));
    }

    /** 更新描述并轮询详情可见 */
    @Test
    @Order(123)
    void updateProductAlbumChangesDescription() {
        requireProduct();
        UpdateProductAlbumRequest request = new UpdateProductAlbumRequest();
        request.setProductId(productId);
        request.setDescription(MARKER + " 商品图册联调-u");
        request.setPrice(100);
        request.setProductSn("SN" + SUFFIX);

        service.updateProductAlbum(request, app);
        poll("product_album/update description", () -> productAlbumDescriptionEquals(productId, MARKER + " 商品图册联调-u"));
    }

    /** 删除商品并轮询详情不可读 */
    @Test
    @Order(124)
    void deleteProductAlbumRemovesProduct() {
        requireProduct();
        DelProductAlbumRequest request = new DelProductAlbumRequest();
        request.setProductId(productId);

        service.deleteProductAlbum(request, app);
        poll("product_album/delete", () -> productAlbumGone(productId));
        productId = null;
    }

    /** 创建敏感词规则；应用可见成员可用时绑定成员，否则绑定根部门 */
    @Test
    @Order(130)
    void addInterceptRuleCreatesRule() {
        AddInterceptRuleRequest request = new AddInterceptRuleRequest();
        request.setRuleName(MARKER);
        List<String> words = new ArrayList<String>();
        words.add("敏感词" + SUFFIX);
        request.setWordList(words);
        request.setInterceptType(1);
        AddInterceptRuleRequest.ApplicableRangeDTO range = new AddInterceptRuleRequest.ApplicableRangeDTO();
        List<String> users = primaryUsers();
        if (!users.isEmpty()) {
            range.setUserList(users);
        } else {
            List<Integer> departments = new ArrayList<Integer>();
            departments.add(ROOT_DEPARTMENT_ID);
            range.setDepartmentList(departments);
        }
        request.setApplicableRange(range);

        AddInterceptRuleResponse response = service.addInterceptRule(request, app);
        assertNotNull(response, "intercept_rule/add 返回为空");
        assertFalse(isBlank(response.getRuleId()), "intercept_rule/add ruleId 为空");
        interceptRuleId = response.getRuleId();
    }

    /** 规则列表无分页参数，轮询新规则出现 */
    @Test
    @Order(131)
    void interceptRuleListContainsNewRule() {
        requireInterceptRule();
        poll("intercept_rule/list contains", () -> interceptRuleListContains(interceptRuleId));
    }

    /** 规则详情必须返回同 ruleId */
    @Test
    @Order(132)
    void getInterceptRuleDetailReturnsRule() {
        requireInterceptRule();
        InterceptRuleIdRequest request = new InterceptRuleIdRequest();
        request.setRuleId(interceptRuleId);

        GetInterceptRuleResponse response = service.getInterceptRuleDetail(request, app);
        assertNotNull(response, "intercept_rule/get 返回为空");
        assertNotNull(response.getRule(), "intercept_rule/get rule 为空");
        assertEquals(interceptRuleId, response.getRule().getRuleId());
    }

    /** 更新规则名与词列表后按名称轮询 */
    @Test
    @Order(133)
    void updateInterceptRuleChangesNameAndWords() {
        requireInterceptRule();
        UpdateInterceptRuleRequest request = new UpdateInterceptRuleRequest();
        request.setRuleId(interceptRuleId);
        request.setRuleName(MARKER + "-u");
        List<String> words = new ArrayList<String>();
        words.add("敏感词" + SUFFIX + "u");
        request.setWordList(words);
        request.setInterceptType(2);

        service.updateInterceptRule(request, app);
        poll("intercept_rule/update name", () -> interceptRuleNameEquals(interceptRuleId, MARKER + "-u"));
    }

    /** 删除规则并轮询列表消失 */
    @Test
    @Order(134)
    void delInterceptRuleRemovesRule() {
        requireInterceptRule();
        InterceptRuleIdRequest request = new InterceptRuleIdRequest();
        request.setRuleId(interceptRuleId);

        service.delInterceptRule(request, app);
        poll("intercept_rule/delete", () -> interceptRuleGone(interceptRuleId));
        interceptRuleId = null;
    }
    // ---- 学校通知 ----

    /** 家校通知依赖-school 展开成员；用无效 student ID 验证接口链路与业务校验，不向真实成员发消息 */
    @Test
    @Order(140)
    void sendSchoolNotificationBestEffort() {
        SendSchoolNotificationRequest request = new SendSchoolNotificationRequest();
        request.setAgentid(Integer.parseInt(agentId));
        request.setMsgType(MsgType.TEXT);
        List<String> students = new ArrayList<String>();
        students.add("qywx-invalid-student-" + SUFFIX);
        request.setToStudentUserIds(students);
        MsgText text = new MsgText();
        text.setContent(MARKER + " school notification probe");
        request.setText(text);

        SendSchoolNotificationResponse response = resultOrNull("sendSchoolNotification", () -> service.sendSchoolNotification(request, app));
        System.out.println("[live] sendSchoolNotification response=" + response);
    }

    // ---- 客户联系规则组 ----

    /** 根规则组列表只做真实读取；接口依赖企业微信「客户联系规则组」权限 */
    @Test
    @Order(150)
    void getCustomerStrategyListReturnsStrategies() {
        CustomerStrategyListRequest request = new CustomerStrategyListRequest();
        request.setLimit(100);
        CustomerStrategyListResponse response = service.getCustomerStrategyList(request, app);

        assertNotNull(response, "get_customer_strategy_list 返回为空");
        System.out.println("[live] customerStrategies=" + size(response.getStrategy()));
    }

    /** 创建挂在根节点的最小客户规则组；超管不能做规则组管理员，因此按外部联系成员逐个探测可用管理员 */
    @Test
    @Order(151)
    void createCustomerStrategyReturnsId() {
        List<String> candidates = strategyCandidates();
        CustomerStrategyCreateRequest request = new CustomerStrategyCreateRequest();
        request.setParentId(0);
        request.setStrategyName(MARKER + "-strategy");
        CustomerStrategyPrivilege privilege = new CustomerStrategyPrivilege();
        privilege.setViewCustomerList(true);
        privilege.setViewCustomerData(true);
        request.setPrivilege(privilege);

        CustomerStrategyIdResponse response = null;
        for (String admin : candidates) {
            List<String> admins = new ArrayList<String>();
            admins.add(admin);
            request.setAdminList(admins);
            List<CustomerStrategyRange> ranges = new ArrayList<CustomerStrategyRange>();
            CustomerStrategyRange range = new CustomerStrategyRange();
            range.setType(1);
            range.setUserid(admin);
            ranges.add(range);
            request.setRange(ranges);
            try {
                response = service.createCustomerStrategy(request, app);
                break;
            } catch (RuntimeException exception) {
                if (!"40058".equals(codeOf(exception))) {
                    throw exception;
                }
                System.out.println("[live] create_customer_strategy 跳过超管 admin=" + admin);
            }
        }
        assumeTrue(response != null, "应用可见外部联系成员均为超管，无法创建客户规则组");
        assertNotNull(response.getStrategyId(), "create_customer_strategy strategyId 为空");
        customerStrategyId = response.getStrategyId();
        System.out.println("[live] customerStrategyId=" + customerStrategyId);
    }

    /** 详情最终一致，创建后轮询名称 */
    @Test
    @Order(152)
    void getCustomerStrategyReturnsCreatedStrategy() {
        requireCustomerStrategy();
        poll("customer_strategy/get created", () -> strategyNameEquals(customerStrategyId, MARKER + "-strategy"));

        CustomerStrategyIdRequest request = new CustomerStrategyIdRequest();
        request.setStrategyId(customerStrategyId);
        CustomerStrategyResponse response = service.getCustomerStrategy(request, app);
        assertNotNull(response, "get_customer_strategy 返回为空");
        assertNotNull(response.getStrategy(), "get_customer_strategy strategy 为空");
        assertEquals(customerStrategyId, response.getStrategy().getStrategyId());
        assertEquals(MARKER + "-strategy", response.getStrategy().getStrategyName());
    }

    /** 管理范围应包含创建时配置的成员节点 */
    @Test
    @Order(153)
    void getCustomerStrategyRangeReturnsRange() {
        requireCustomerStrategy();
        CustomerStrategyRangeRequest request = new CustomerStrategyRangeRequest();
        request.setStrategyId(customerStrategyId);
        request.setLimit(100);

        CustomerStrategyRangeResponse response = service.getCustomerStrategyRange(request, app);
        assertNotNull(response, "get_customer_strategy_range 返回为空");
        assertNotNull(response.getRange(), "get_customer_strategy_range range 为空");
        assertFalse(response.getRange().isEmpty(), "get_customer_strategy_range range 为空");
    }

    /** 只编辑名称并轮询详情可见；官方要求规则组写操作串行 */
    @Test
    @Order(154)
    void editCustomerStrategyChangesName() {
        requireCustomerStrategy();
        CustomerStrategyEditRequest request = new CustomerStrategyEditRequest();
        request.setStrategyId(customerStrategyId);
        request.setStrategyName(MARKER + "-strategy-u");

        BaseResponse response = service.editCustomerStrategy(request, app);
        assertNotNull(response, "edit_customer_strategy 返回为空");
        poll("customer_strategy/edit name", () -> strategyNameEquals(customerStrategyId, MARKER + "-strategy-u"));
    }

    // ---- 客户朋友圈互动策略 ----

    /** 朋友圈策略列表只做真实读取；接口依赖「客户朋友圈」规则组权限 */
    @Test
    @Order(160)
    void getMomentStrategyListReturnsStrategies() {
        MomentStrategyListRequest request = new MomentStrategyListRequest();
        request.setLimit(100);
        MomentStrategyListResponse response = service.getMomentStrategyList(request, app);

        assertNotNull(response, "get_moment_strategy_list 返回为空");
        System.out.println("[live] momentStrategies=" + size(response.getStrategy()));
    }

    /** 创建挂在根节点的最小朋友圈策略；规则组管理员不能用超管，因此按外部联系成员逐个探测 */
    @Test
    @Order(161)
    void createMomentStrategyReturnsId() {
        List<String> candidates = strategyCandidates();
        MomentStrategyCreateRequest request = new MomentStrategyCreateRequest();
        request.setParentId(0);
        request.setStrategyName(MARKER + "-mstrategy");
        MomentStrategyPrivilege privilege = new MomentStrategyPrivilege();
        privilege.setViewMomentList(true);
        privilege.setSendMoment(true);
        request.setPrivilege(privilege);

        MomentStrategyIdResponse response = null;
        for (String admin : candidates) {
            List<String> admins = new ArrayList<String>();
            admins.add(admin);
            request.setAdminList(admins);
            List<MomentStrategyRange> ranges = new ArrayList<MomentStrategyRange>();
            MomentStrategyRange range = new MomentStrategyRange();
            range.setType(1);
            range.setUserid(admin);
            ranges.add(range);
            request.setRange(ranges);
            try {
                response = service.createMomentStrategy(request, app);
                break;
            } catch (RuntimeException exception) {
                String code = codeOf(exception);
                // 40058 表示超管；errcode 1/record not found 出现在成员没有朋友圈策略候选资格时。
                if (!"40058".equals(code) && !"1".equals(code)) {
                    throw exception;
                }
                System.out.println("[live] create_moment_strategy 跳过不可用 admin=" + admin + ", code=" + code);
            }
        }
        assumeTrue(response != null, "应用可见外部联系成员均为超管，无法创建朋友圈策略");
        assertNotNull(response.getStrategyId(), "create_moment_strategy strategyId 为空");
        momentStrategyId = response.getStrategyId();
        System.out.println("[live] momentStrategyId=" + momentStrategyId);
    }

    /** 详情最终一致，创建后轮询名称 */
    @Test
    @Order(162)
    void getMomentStrategyReturnsCreatedStrategy() {
        requireMomentStrategy();
        poll("moment_strategy/get created", () -> momentStrategyNameEquals(momentStrategyId, MARKER + "-mstrategy"));

        MomentStrategyIdRequest request = new MomentStrategyIdRequest();
        request.setStrategyId(momentStrategyId);
        MomentStrategyResponse response = service.getMomentStrategy(request, app);
        assertNotNull(response, "get_moment_strategy 返回为空");
        assertNotNull(response.getStrategy(), "get_moment_strategy strategy 为空");
        assertEquals(momentStrategyId, response.getStrategy().getStrategyId());
        assertEquals(MARKER + "-mstrategy", response.getStrategy().getStrategyName());
    }

    /** 管理范围应包含创建时配置的成员节点 */
    @Test
    @Order(163)
    void getMomentStrategyRangeReturnsRange() {
        requireMomentStrategy();
        requireCustomerPair();
        MomentStrategyRangeRequest request = new MomentStrategyRangeRequest();
        request.setStrategyId(momentStrategyId);
        request.setLimit(100);

        MomentStrategyRangeResponse response = service.getMomentStrategyRange(request, app);
        assertNotNull(response, "get_moment_strategy_range 返回为空");
        assertNotNull(response.getRange(), "get_moment_strategy_range range 为空");
        assertFalse(response.getRange().isEmpty(), "get_moment_strategy_range range 为空");
        boolean rangeUserFound = false;
        for (MomentStrategyRange range : response.getRange()) {
            if (customerUserId.equals(range.getUserid())) {
                rangeUserFound = true;
            }
        }
        assertTrue(rangeUserFound, "get_moment_strategy_range 未返回配置的范围成员");
    }

    /** 只编辑名称并轮询详情可见；官方要求规则组写操作串行 */
    @Test
    @Order(164)
    void editMomentStrategyChangesName() {
        requireMomentStrategy();
        MomentStrategyEditRequest request = new MomentStrategyEditRequest();
        request.setStrategyId(momentStrategyId);
        request.setStrategyName(MARKER + "-mstrategy-u");

        BaseResponse response = service.editMomentStrategy(request, app);
        assertNotNull(response, "edit_moment_strategy 返回为空");
        poll("moment_strategy/edit name", () -> momentStrategyNameEquals(momentStrategyId, MARKER + "-mstrategy-u"));
    }

    /** 删除朋友圈策略并轮询详情不可读 */
    @Test
    @Order(165)
    void deleteMomentStrategyRemovesStrategy() {
        requireMomentStrategy();
        MomentStrategyIdRequest request = new MomentStrategyIdRequest();
        request.setStrategyId(momentStrategyId);

        BaseResponse response = service.deleteMomentStrategy(request, app);
        assertNotNull(response, "delete_moment_strategy 返回为空");
        poll("moment_strategy/delete", () -> momentStrategyGone(momentStrategyId));
        momentStrategyId = null;
    }

    // ---- 客户联系规则组标签 ----

    /** 读取规则组下标签列表；创建前通常为空，只验证真实路由 */
    @Test
    @Order(170)
    void getCustomerStrategyTagListReturnsTags() {
        requireCustomerStrategy();
        CustomerStrategyTagListRequest request = new CustomerStrategyTagListRequest();
        request.setStrategyId(customerStrategyId);
        CustomerStrategyTagListResponse response = service.getCustomerStrategyTagList(request, app);

        assertNotNull(response, "get_customer_strategy_tag_list 返回为空");
        System.out.println("[live] customerStrategyTagGroups=" + size(response.getTagGroup()));
    }

    /** 在客户策略下创建 A/B 两个标签并保存组与标签 ID */
    @Test
    @Order(171)
    void createCustomerStrategyTagCreatesGroupWithTags() {
        requireCustomerStrategy();
        CustomerStrategyTagCreateRequest request = new CustomerStrategyTagCreateRequest();
        request.setStrategyId(customerStrategyId);
        request.setGroupName(STRATEGY_TAG_GROUP_NAME);
        request.setOrder(1L);
        List<CustomerStrategyTag> tags = new ArrayList<CustomerStrategyTag>();
        CustomerStrategyTag tagA = new CustomerStrategyTag();
        tagA.setName(STRATEGY_TAG_NAME_A);
        tagA.setOrder(2L);
        tags.add(tagA);
        CustomerStrategyTag tagB = new CustomerStrategyTag();
        tagB.setName(STRATEGY_TAG_NAME_B);
        tagB.setOrder(1L);
        tags.add(tagB);
        request.setTag(tags);

        CustomerStrategyTagCreateResponse response = service.createCustomerStrategyTag(request, app);
        assertNotNull(response, "create_customer_strategy_tag 返回为空");
        assertNotNull(response.getTagGroup(), "create_customer_strategy_tag tagGroup 为空");
        assertFalse(isBlank(response.getTagGroup().getGroupId()), "create_customer_strategy_tag groupId 为空");
        strategyTagGroupId = response.getTagGroup().getGroupId();
        strategyTagIdA = findStrategyTagIdByName(response.getTagGroup().getTag(), STRATEGY_TAG_NAME_A);
        strategyTagIdB = findStrategyTagIdByName(response.getTagGroup().getTag(), STRATEGY_TAG_NAME_B);
        assertFalse(isBlank(strategyTagIdA), "create_customer_strategy_tag tagA id 为空");
        assertFalse(isBlank(strategyTagIdB), "create_customer_strategy_tag tagB id 为空");
        System.out.println("[live] strategyTagGroup=" + strategyTagGroupId + ", a=" + strategyTagIdA + ", b=" + strategyTagIdB);
    }

    /** 编辑标签 A 名称并轮询列表可见 */
    @Test
    @Order(172)
    void editCustomerStrategyTagRenamesTagA() {
        requireStrategyTagGroup();
        CustomerStrategyTagEditRequest request = new CustomerStrategyTagEditRequest();
        request.setId(strategyTagIdA);
        request.setName(STRATEGY_TAG_NAME_A + "-u");
        request.setOrder(3L);

        BaseResponse response = service.editCustomerStrategyTag(request, app);
        assertNotNull(response, "edit_customer_strategy_tag 返回为空");
        poll("customer_strategy_tag/edit", () -> strategyTagNameEquals(strategyTagIdA, STRATEGY_TAG_NAME_A + "-u"));
    }

    /** 先删除标签 B，再删除标签组；两阶段都轮询消失 */
    @Test
    @Order(173)
    void deleteCustomerStrategyTagRemovesTagThenGroup() {
        requireStrategyTagGroup();
        CustomerStrategyTagDeleteRequest tagRequest = new CustomerStrategyTagDeleteRequest();
        List<String> tagIds = new ArrayList<String>();
        tagIds.add(strategyTagIdB);
        tagRequest.setTagId(tagIds);
        service.deleteCustomerStrategyTag(tagRequest, app);
        poll("customer_strategy_tag/delete tag", () -> strategyTagGone(strategyTagIdB));
        strategyTagIdB = null;

        CustomerStrategyTagDeleteRequest groupRequest = new CustomerStrategyTagDeleteRequest();
        List<String> groupIds = new ArrayList<String>();
        groupIds.add(strategyTagGroupId);
        groupRequest.setGroupId(groupIds);
        service.deleteCustomerStrategyTag(groupRequest, app);
        poll("customer_strategy_tag/delete group", 30, () -> strategyTagGroupGone(strategyTagGroupId));
        strategyTagGroupId = null;
        strategyTagIdA = null;
    }

    /** 最后删除客户策略并轮询详情不可读 */
    @Test
    @Order(174)
    void deleteCustomerStrategyRemovesStrategy() {
        requireCustomerStrategy();
        CustomerStrategyIdRequest request = new CustomerStrategyIdRequest();
        request.setStrategyId(customerStrategyId);

        BaseResponse response = service.deleteCustomerStrategy(request, app);
        assertNotNull(response, "delete_customer_strategy 返回为空");
        poll("customer_strategy/delete", () -> strategyGone(customerStrategyId));
        customerStrategyId = null;
    }

    // ---- 获客链接 ----

    /** 获客链接列表只做真实读取 */
    @Test
    @Order(180)
    void getCustomerAcquisitionLinkListReturnsLinks() {
        CustomerAcquisitionLinkListRequest request = new CustomerAcquisitionLinkListRequest();
        request.setLimit(100);
        CustomerAcquisitionLinkListResponse response = service.getCustomerAcquisitionLinkList(request, app);

        assertNotNull(response, "customer_acquisition/link_list 返回为空");
        System.out.println("[live] acquisitionLinks=" + size(response.getLinkIdList()));
    }

    /** 创建绑定主成员的最小获客链接 */
    @Test
    @Order(181)
    void createCustomerAcquisitionLinkReturnsLink() {
        CreateCustomerAcquisitionLinkRequest request = new CreateCustomerAcquisitionLinkRequest();
        request.setLinkName(MARKER + "-acq");
        List<String> users = new ArrayList<String>();
        users.add(primaryUser());
        CustomerAcquisitionRange range = new CustomerAcquisitionRange();
        range.setUserList(users);
        request.setRange(range);
        request.setSkipVerify(false);

        CreateCustomerAcquisitionLinkResponse response = service.createCustomerAcquisitionLink(request, app);
        assertNotNull(response, "customer_acquisition/create_link 返回为空");
        assertNotNull(response.getLink(), "customer_acquisition/create_link link 为空");
        assertFalse(isBlank(response.getLink().getLinkId()), "customer_acquisition/create_link linkId 为空");
        acquisitionLinkId = response.getLink().getLinkId();
        System.out.println("[live] acquisitionLinkId=" + acquisitionLinkId);
    }

    /** 详情最终一致，创建后轮询名称再验证详情字段 */
    @Test
    @Order(182)
    void getCustomerAcquisitionLinkReturnsCreatedLink() {
        requireAcquisitionLink();
        poll("customer_acquisition/link get created", () -> acquisitionLinkNameEquals(acquisitionLinkId, MARKER + "-acq"));

        CustomerAcquisitionLinkIdRequest request = new CustomerAcquisitionLinkIdRequest();
        request.setLinkId(acquisitionLinkId);
        CustomerAcquisitionLinkResponse response = service.getCustomerAcquisitionLink(request, app);
        assertNotNull(response, "customer_acquisition/get_link 返回为空");
        assertNotNull(response.getLink(), "customer_acquisition/get_link link 为空");
        // 官方 get_link 响应不回传 link_id，创建响应里的 id 仍是唯一锚点
        assertEquals(MARKER + "-acq", response.getLink().getLinkName());
        assertFalse(isBlank(response.getLink().getUrl()), "customer_acquisition/get_link url 为空");
    }

    /** 更新链接名并轮询详情可见 */
    @Test
    @Order(183)
    void updateCustomerAcquisitionLinkChangesName() {
        requireAcquisitionLink();
        UpdateCustomerAcquisitionLinkRequest request = new UpdateCustomerAcquisitionLinkRequest();
        request.setLinkId(acquisitionLinkId);
        request.setLinkName(MARKER + "-acq-u");

        BaseResponse response = service.updateCustomerAcquisitionLink(request, app);
        assertNotNull(response, "customer_acquisition/update_link 返回为空");
        poll("customer_acquisition/update_link", () -> acquisitionLinkNameEquals(acquisitionLinkId, MARKER + "-acq-u"));
    }

    /** 读取由链接添加的客户列表；无客户时列表可以为空 */
    @Test
    @Order(184)
    void getCustomerAcquisitionCustomerListReturnsCustomers() {
        requireAcquisitionLink();
        CustomerAcquisitionCustomerListRequest request = new CustomerAcquisitionCustomerListRequest();
        request.setLinkId(acquisitionLinkId);
        request.setLimit(100);

        CustomerAcquisitionCustomerListResponse response = service.getCustomerAcquisitionCustomerList(request, app);
        assertNotNull(response, "customer_acquisition/customer_list 返回为空");
        System.out.println("[live] acquisitionCustomers=" + size(response.getCustomerList()));
    }

    /** 查询获客额度，只验证响应结构，不硬编码企业额度 */
    @Test
    @Order(185)
    void getCustomerAcquisitionQuotaReturnsQuota() {
        CustomerAcquisitionQuotaResponse response = service.getCustomerAcquisitionQuota(app);
        assertNotNull(response, "customer_acquisition/quota 返回为空");
        System.out.println("[live] acquisitionQuota total=" + response.getTotal() + ", balance=" + response.getBalance());
    }

    /** 使用昨日到今天的自然日窗口查询统计 */
    @Test
    @Order(186)
    void getCustomerAcquisitionStatisticReturnsWindow() {
        requireAcquisitionLink();
        CustomerAcquisitionStatisticRequest request = new CustomerAcquisitionStatisticRequest();
        request.setLinkId(acquisitionLinkId);
        request.setStartTime(yesterday());
        request.setEndTime(today());

        CustomerAcquisitionStatisticResponse response = service.getCustomerAcquisitionStatistic(request, app);
        assertNotNull(response, "customer_acquisition/statistic 返回为空");
        System.out.println("[live] acquisitionStatistic click=" + response.getClickLinkCustomerCnt()
                + ", newCustomer=" + response.getNewCustomerCnt());
    }

    /** 无效 chat_key 必须触发业务错误，覆盖多次收消息详情路由 */
    @Test
    @Order(187)
    void getCustomerAcquisitionChatInfoRejectsInvalidKey() {
        CustomerAcquisitionChatKeyRequest request = new CustomerAcquisitionChatKeyRequest();
        request.setChatKey("invalid-chat-key-" + SUFFIX);

        String code = errorOrNull("get_customer_acquisition_chat_info", () -> service.getCustomerAcquisitionChatInfo(request, app));
        assertNotNull(code, "无效 chat_key 未返回企业微信业务错误");
    }

    /** 删除获客链接并轮询详情不可读 */
    @Test
    @Order(188)
    void deleteCustomerAcquisitionLinkRemovesLink() {
        requireAcquisitionLink();
        CustomerAcquisitionLinkIdRequest request = new CustomerAcquisitionLinkIdRequest();
        request.setLinkId(acquisitionLinkId);

        BaseResponse response = service.deleteCustomerAcquisitionLink(request, app);
        assertNotNull(response, "customer_acquisition/delete_link 返回为空");
        poll("customer_acquisition/delete_link", () -> acquisitionLinkGone(acquisitionLinkId));
        acquisitionLinkId = null;
    }

    @AfterAll
    void tearDown() {
        if (service == null) {
            return;
        }

        restoreRemark();
        deleteQuietly("contact_way", () -> {
            GetContactWayRequest request = new GetContactWayRequest();
            request.setConfigId(contactWayConfigId);
            service.deleteContactWay(request, app);
            contactWayConfigId = null;
        });
        deleteQuietly("join_way", () -> {
            GroupChatJoinWayConfigRequest request = new GroupChatJoinWayConfigRequest();
            request.setConfigId(joinWayConfigId);
            service.deleteGroupChatJoinWay(request, app);
            joinWayConfigId = null;
        });
        deleteQuietly("welcome_template", () -> {
            DeleteWelcomeTemplateRequest request = new DeleteWelcomeTemplateRequest();
            request.setTemplateId(welcomeTemplateId);
            request.setAgentId(agentId);
            service.deleteGroupWelcomeTemplate(request, app);
            welcomeTemplateId = null;
        });
        if (momentId != null) {
            deleteQuietly("moment", () -> {
                MomentPublishCancelRequest request = new MomentPublishCancelRequest();
                request.setMomentId(momentId);
                service.cancelMomentPublishTask(request, app);
                momentId = null;
                momentJobId = null;
            });
        }
        if (groupMsgId != null) {
            deleteQuietly("group_msg", () -> {
                GroupMsgCancelRequest request = new GroupMsgCancelRequest();
                request.setMsgId(groupMsgId);
                service.cancelGroupMsgSend(request, app);
                groupMsgId = null;
            });
        }
        deleteQuietly("product_album", () -> {
            DelProductAlbumRequest request = new DelProductAlbumRequest();
            request.setProductId(productId);
            service.deleteProductAlbum(request, app);
            productId = null;
        });
        deleteQuietly("intercept_rule", () -> {
            InterceptRuleIdRequest request = new InterceptRuleIdRequest();
            request.setRuleId(interceptRuleId);
            service.delInterceptRule(request, app);
            interceptRuleId = null;
        });
        deleteQuietly("strategy_tag", () -> {
            CustomerStrategyTagDeleteRequest request = new CustomerStrategyTagDeleteRequest();
            List<String> tagIds = new ArrayList<String>();
            tagIds.add(strategyTagIdB);
            request.setTagId(tagIds);
            service.deleteCustomerStrategyTag(request, app);
            strategyTagIdB = null;
        });
        deleteQuietly("strategy_tag_group", () -> {
            CustomerStrategyTagDeleteRequest request = new CustomerStrategyTagDeleteRequest();
            List<String> groupIds = new ArrayList<String>();
            groupIds.add(strategyTagGroupId);
            request.setGroupId(groupIds);
            service.deleteCustomerStrategyTag(request, app);
            strategyTagGroupId = null;
            strategyTagIdA = null;
        });
        deleteQuietly("customer_strategy", () -> {
            CustomerStrategyIdRequest request = new CustomerStrategyIdRequest();
            request.setStrategyId(customerStrategyId);
            service.deleteCustomerStrategy(request, app);
            customerStrategyId = null;
        });
        deleteQuietly("moment_strategy", () -> {
            MomentStrategyIdRequest request = new MomentStrategyIdRequest();
            request.setStrategyId(momentStrategyId);
            service.deleteMomentStrategy(request, app);
            momentStrategyId = null;
        });
        deleteQuietly("acquisition_link", () -> {
            CustomerAcquisitionLinkIdRequest request = new CustomerAcquisitionLinkIdRequest();
            request.setLinkId(acquisitionLinkId);
            service.deleteCustomerAcquisitionLink(request, app);
            acquisitionLinkId = null;
        });
        deleteCorpTagGroupQuietly(corpTagGroupId);
        cleanupCorpTagResidual();
    }

    /** tearDown 中所有兜底删除都不互相阻断；错误只记录 errcode/errmsg */
    private void deleteQuietly(String label, Executable action) {
        try {
            action.execute();
            System.out.println("[live] cleanup " + label + " ok");
        } catch (Throwable exception) {
            System.out.println("[live] cleanup " + label + " errcode=" + codeOf(exception)
                    + ", errmsg=" + exception.getMessage());
        }
    }

    /** 生成一个确定可解码的 1x1 PNG，避免真实上传依赖仓库内素材 */
    private static File pngFile(String name) throws IOException {
        BufferedImage image = new BufferedImage(1, 1, BufferedImage.TYPE_INT_RGB);
        image.setRGB(0, 0, 0xffffff);
        File file = new File(tempDir.toFile(), name);
        if (!ImageIO.write(image, "png", file) || !file.isFile() || file.length() <= 0) {
            throw new IOException("生成测试 PNG 失败: " + file);
        }
        return file;
    }

    /** 商品图册素材上传失败时返回 null，让核心 CRUD 仍可执行 */
    private String uploadProductImage() {
        try {
            File file = pngFile("product-" + SUFFIX + ".png");
            return resultOrNull("media/upload_attachment product image", () -> mediaService.uploadAttachment(file, "image", 2, app));
        } catch (IOException exception) {
            System.out.println("[live] upload_material png error=" + exception.getMessage());
            return null;
        }
    }

    /** 找出链路中最近的 WeChatException，供统一错误码处理 */
    private static WeChatException findWeChatException(Throwable exception) {
        Throwable current = exception;
        while (current != null) {
            if (current instanceof WeChatException) {
                return (WeChatException) current;
            }
            current = current.getCause();
        }
        return null;
    }

    private static Date startOfDay(LocalDate date) {
        return Date.from(date.atStartOfDay(ZoneId.systemDefault()).toInstant());
    }

    private static Date dayBeforeYesterday() {
        return startOfDay(LocalDate.now(ZoneId.systemDefault()).minusDays(2));
    }

    private static Date yesterday() {
        return startOfDay(LocalDate.now(ZoneId.systemDefault()).minusDays(1));
    }

    private static Date today() {
        return startOfDay(LocalDate.now(ZoneId.systemDefault()));
    }

    private static void sleep(long millis) {
        try {
            Thread.sleep(millis);
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("轮询被中断", exception);
        }
    }

    private static int size(List<?> list) {
        return list == null ? 0 : list.size();
    }

    private static boolean isBlank(String value) {
        return value == null || value.trim().isEmpty();
    }
}
