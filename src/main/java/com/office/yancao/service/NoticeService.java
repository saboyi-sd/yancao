package com.office.yancao.service;

import com.github.pagehelper.PageHelper;
import com.github.pagehelper.PageInfo;
import com.office.yancao.dto.NoticeDTO;
import com.office.yancao.dto.NoticeRespDto;
import com.office.yancao.dto.PromotionDTO;
import com.office.yancao.dto.PromotionQueryDTO;
import com.office.yancao.dto.PromotionSaveDTO;
import com.office.yancao.dto.UnreadUserDTO;
import com.office.yancao.entity.*;
import com.office.yancao.mapper.NoticeMapper;
import com.office.yancao.mapper.UserMapper;
import com.office.yancao.mapper.WorkGroupMapper;
import com.office.yancao.service.admin.MqttService;
import com.office.yancao.untils.BusinessException;
import com.office.yancao.untils.CurrentUserContext;
import org.jsoup.Jsoup;
import org.jsoup.safety.Whitelist;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.util.StringUtils;

import java.util.*;

@Service
public class NoticeService {

    private static final Logger log = LoggerFactory.getLogger(NoticeService.class);

    private final NoticeMapper noticeMapper;
    private final UserMapper userMapper;
    private final WorkGroupMapper workGroupMapper;
    private final MqttService mqttService;

    public NoticeService(NoticeMapper noticeMapper, UserMapper userMapper,
                         WorkGroupMapper workGroupMapper, MqttService mqttService) {
        this.noticeMapper = noticeMapper;
        this.userMapper = userMapper;
        this.workGroupMapper = workGroupMapper;
        this.mqttService = mqttService;
    }


    @Transactional(rollbackFor = Exception.class)
    public void publishNotice(NoticeDTO dto) {
        User publisher = requireContentManager();
        if (dto == null || !StringUtils.hasText(dto.getTitle())
                || !StringUtils.hasText(dto.getContent())
                || !StringUtils.hasText(dto.getType())) {
            throw new BusinessException(400, "公告标题、内容和发布范围不能为空");
        }
        if (!Arrays.asList("ALL", "WORK_GROUP", "PARTY_BRANCH", "DYNAMIC_GROUP")
                .contains(dto.getType())) {
            throw new BusinessException(400, "公告发布范围不正确");
        }
        Notice notice = new Notice();
        notice.setContent(sanitizeHtml(dto.getContent()));
        notice.setCreatedBy(publisher.getUsername());
        notice.setTitle(dto.getTitle().trim());
        notice.setType(dto.getType());
        // 处理可能为空的图片数组
        String images = (dto.getImages() != null && !dto.getImages().isEmpty())
                ? String.join(",", dto.getImages())
                : "";
        String files = (dto.getFilesUrl() != null && !dto.getFilesUrl().isEmpty())
                ? String.join(",", dto.getFilesUrl())
                : "";
        String originFiles = (dto.getOriginalFileNames() != null && !dto.getOriginalFileNames().isEmpty())
                ? String.join(",", dto.getOriginalFileNames())
                : "";
        String videos = (dto.getVideoUrls() != null && !dto.getVideoUrls().isEmpty())
                ? String.join(",", dto.getVideoUrls())
                : "";
        notice.setFilesUrl(files);
        notice.setFilesName(originFiles);
        notice.setVideoUrl(videos);
        notice.setImages(images);
        noticeMapper.insertNotice(notice);
        List<Long> usersList = new ArrayList<>();
        if ("ALL".equals(dto.getType())) {
            String userClass = userMapper.getUserClassById(publisher.getId());
            usersList = userMapper.getUserByClass(userClass);
        } else if ("WORK_GROUP".equals(dto.getType())) {
            requireRangeIds(dto);
            for (String classes : dto.getRangeIds()){
                usersList.addAll(userMapper.getUserByClass(classes));
            }
        } else if ("PARTY_BRANCH".equals(dto.getType())) {
            requireRangeIds(dto);
            for (String id : dto.getRangeIds()){
                if (id.equals("3")){
                    usersList.addAll(userMapper.getUserByParty("第一党支部", "甲小组"));
                }else if (id.equals("4")){
                    usersList.addAll(userMapper.getUserByParty("第一党支部", "白小组"));
                }else if (id.equals("5")){
                    usersList.addAll(userMapper.getUserByParty("第二党支部", "乙小组"));
                }else{
                    usersList.addAll(userMapper.getUserByParty("第二党支部", "白小组"));
                }
            }
        } else {
            // 根据用户ID和小组名字
            requireRangeIds(dto);
            for (String GroupId : dto.getRangeIds()){
                usersList.addAll(workGroupMapper.getUsersById(Long.valueOf(GroupId), publisher.getId()));
            }
        }
        List<Long> receiverIds = new ArrayList<>(new LinkedHashSet<>(usersList));
        for (Long userId : receiverIds) {
            NoticeReceiver noticeReceiver = new NoticeReceiver();
            noticeReceiver.setNoticeId(notice.getId());
            noticeReceiver.setUserId(userId);
            noticeMapper.insertReceiver(noticeReceiver);
        }
        publishNoticeAfterCommit(notice, receiverIds);
    }




    public List<NoticeRespDto> listNoticesForCurrentUser() {
        Long userId = CurrentUserContext.requireUserId();
        List<NoticeRespDto> res = noticeMapper.listNoticesForUser(userId);
        // return noticeMapper.listNoticesForUser(userId, startTime, endTime);
        return res;
    }

    public ReadStats getReadStats(Long noticeId) {
        requireContentManager();
        return noticeMapper.getReadStats(noticeId);
    }

    public Notice getNoticeDetail(Long noticeId) {
        if (noticeId == null) {
            throw new BusinessException(400, "公告ID不能为空");
        }
        Long userId = CurrentUserContext.requireUserId();
        Notice noticeDetail = noticeMapper.getNoticeDetail(noticeId);
        if (noticeDetail == null) {
            throw new BusinessException(404, "公告不存在");
        }
        User currentUser = userMapper.getUsersById(userId);
        if (!isContentManager(currentUser) && noticeMapper.countReceiver(noticeId, userId) == 0) {
            throw new BusinessException(403, "无权查看该公告");
        }
        noticeDetail.setContent(sanitizeHtml(noticeDetail.getContent()));
        String imageStr = noticeDetail.getImages();
        String filesStr = noticeDetail.getFilesUrl();
        String fileOrigin = noticeDetail.getFilesName();
        String video = noticeDetail.getVideoUrl();
        List<String> images = (imageStr == null || imageStr.isEmpty())
                ? Collections.emptyList()
                : Arrays.asList(imageStr.split(","));

        List<String> files = (filesStr == null || filesStr.isEmpty())
                ? Collections.emptyList()
                : Arrays.asList(filesStr.split(","));

        List<String> origin = (fileOrigin == null || fileOrigin.isEmpty())
                ? Collections.emptyList()
                : Arrays.asList(fileOrigin.split(","));

        List<String> videos = (video == null || video.isEmpty())
                ? Collections.emptyList()
                : Arrays.asList(video.split(","));
        noticeDetail.setImagesUrl(images);
        noticeDetail.setFileUrls(files);
        noticeDetail.setFileOriginUrls(origin);
        noticeDetail.setVideoUrls(videos);
        return noticeDetail;
    }

    public void markAsRead(Long noticeId) {
        if (noticeId == null) {
            throw new BusinessException(400, "公告ID不能为空");
        }
        noticeMapper.setMarkAsRead(noticeId, CurrentUserContext.requireUserId());
    }

    public Map<String, Object> getUnreadUsers(Long noticeId) {
        requireContentManager();
        List<UnreadUserDTO> unreadUsers = noticeMapper.selectUnreadUsersByNoticeId(noticeId);

        Map<String, Object> result = new HashMap<>();
        result.put("users", unreadUsers);
        result.put("unreadCount", unreadUsers.size());

        return result;
    }



    public PageInfo<PromotionDTO> pagePromotions(PromotionQueryDTO query) {
        requireContentManager();
        PromotionQueryDTO safeQuery = query == null ? new PromotionQueryDTO() : query;
        int pageNum = safeQuery.getPageNum() == null || safeQuery.getPageNum() < 1
                ? 1 : safeQuery.getPageNum();
        int pageSize = safeQuery.getPageSize() == null || safeQuery.getPageSize() < 1
                ? 10 : Math.min(safeQuery.getPageSize(), 100);
        validateBannerFilter(safeQuery.getIsBanner());
        PageHelper.startPage(pageNum, pageSize);
        List<PromotionDTO> promotions = noticeMapper.selectPromotionList(
                trimToNull(safeQuery.getKeyword()), safeQuery.getIsBanner());
        promotions.forEach(this::sanitizePromotionContent);
        return new PageInfo<>(promotions);
    }

    public List<PromotionDTO> listPromotions(String keyword, Integer isBanner) {
        requireContentManager();
        validateBannerFilter(isBanner);
        List<PromotionDTO> promotions = noticeMapper.selectPromotionList(trimToNull(keyword), isBanner);
        promotions.forEach(this::sanitizePromotionContent);
        return promotions;
    }

    public PromotionDTO getPromotion(Long id) {
        PromotionDTO promotion = requirePromotion(id);
        sanitizePromotionContent(promotion);
        return promotion;
    }

    @Transactional(rollbackFor = Exception.class)
    public Long createPromotion(PromotionSaveDTO dto) {
        User creator = requireContentManager();
        Article article = toPromotionEntity(dto, creator.getId().intValue());
        noticeMapper.insertPromotion(article);
        return article.getId();
    }

    @Transactional(rollbackFor = Exception.class)
    public void updatePromotion(Long id, PromotionSaveDTO dto) {
        requireContentManager();
        requirePromotion(id);
        Article article = toPromotionEntity(dto, null);
        article.setId(id);
        if (noticeMapper.updatePromotionArticle(article) == 0) {
            throw new BusinessException(404, "宣传信息不存在");
        }
    }

    @Transactional(rollbackFor = Exception.class)
    public void updatePromotionBanner(Long id, Boolean isBanner) {
        requireContentManager();
        if (isBanner == null) {
            throw new BusinessException(400, "轮播状态不能为空");
        }
        PromotionDTO existing = requirePromotion(id);
        if (isBanner && !StringUtils.hasText(existing.getCoverImage())) {
            throw new BusinessException(400, "加入轮播前请先上传封面图片");
        }
        if (noticeMapper.updatePromotionBanner(id, isBanner ? 1 : 0) == 0) {
            throw new BusinessException(404, "宣传信息不存在");
        }
    }

    @Transactional(rollbackFor = Exception.class)
    public void deletePromotion(Long id) {
        requireContentManager();
        if (noticeMapper.softDeletePromotion(id) == 0) {
            throw new BusinessException(404, "宣传信息不存在");
        }
    }

    public List<PromotionDTO> getArticleBanner() {
        List<PromotionDTO> promotions = noticeMapper.selectPromotionList(null, 1);
        promotions.forEach(this::sanitizePromotionContent);
        return promotions;
    }

    /**
     * 向单个用户发送公告通知
     */
    private void sendNoticeNotification(Long userId, Notice notice) {
        // 构建通知消息
        Map<String, Object> noticeMsg = new HashMap<>();
        noticeMsg.put("msgId", "NOTICE_" + notice.getId() + "_" + System.currentTimeMillis());
        noticeMsg.put("type", "NOTICE_PUBLISHED");
        noticeMsg.put("priority", "MEDIUM"); // 公告通常设为中等优先级
        noticeMsg.put("title", "新公告通知");
        noticeMsg.put("content", "您收到一条新公告：" + notice.getTitle());
        noticeMsg.put("noticeId", notice.getId());
        noticeMsg.put("noticeTitle", notice.getTitle());
        noticeMsg.put("publisher", notice.getCreatedBy());
        noticeMsg.put("publishTime", new Date());

        // 修复：将 Map.of() 替换为 HashMap 初始化（兼容 Java 8）
        // 1. 构建 action 的 params 子Map
        Map<String, Object> actionParams = new HashMap<>();
        actionParams.put("noticeId", notice.getId());
        // 2. 构建 action 主Map
        Map<String, Object> actionMap = new HashMap<>();
        actionMap.put("type", "OPEN_NOTICE");
        actionMap.put("params", actionParams);
        // 3. 将 actionMap 放入通知消息
        noticeMsg.put("action", actionMap);

        noticeMsg.put("requireAck", true);
        noticeMsg.put("sound", "notice_alert");
        noticeMsg.put("vibrate", true);

        // 发送到用户个人主题
        String topic = "workshop/" + userId + "/notice";
        mqttService.publishMessage(topic, noticeMsg, 1, false);
    }

    public PromotionDTO getArticleDetail(Long id) {
        return getPromotion(id);
    }

    private PromotionDTO requirePromotion(Long id) {
        if (id == null) {
            throw new BusinessException(400, "宣传ID不能为空");
        }
        PromotionDTO promotion = noticeMapper.selectPromotionById(id);
        if (promotion == null) {
            throw new BusinessException(404, "宣传信息不存在");
        }
        return promotion;
    }

    private Article toPromotionEntity(PromotionSaveDTO dto, Integer createdBy) {
        if (dto == null || !StringUtils.hasText(dto.getTitle())
                || !StringUtils.hasText(dto.getContent())) {
            throw new BusinessException(400, "宣传标题和内容不能为空");
        }
        Article article = new Article();
        article.setTitle(dto.getTitle().trim());
        article.setContent(sanitizeHtml(dto.getContent()));
        article.setText(StringUtils.hasText(dto.getText())
                ? dto.getText().trim() : Jsoup.parse(article.getContent()).text());
        article.setCoverImage(resolveCoverImage(dto));
        article.setType(StringUtils.hasText(dto.getType()) ? dto.getType() : "rich_text");
        article.setImageCount(dto.getImageCount() == null ? 0 : dto.getImageCount());
        article.setCreatedBy(createdBy);
        article.setIsBanner(Boolean.TRUE.equals(dto.getIsBanner()) ? 1 : 0);
        if (article.getIsBanner() == 1 && !StringUtils.hasText(article.getCoverImage())) {
            throw new BusinessException(400, "加入轮播前请先上传封面图片");
        }
        return article;
    }

    private String resolveCoverImage(PromotionSaveDTO dto) {
        if (StringUtils.hasText(dto.getCoverImage())) {
            return dto.getCoverImage().trim();
        }
        if (dto.getCoverImages() != null) {
            for (String cover : dto.getCoverImages()) {
                if (StringUtils.hasText(cover)) {
                    return cover.trim();
                }
            }
        }
        return null;
    }

    private void sanitizePromotionContent(PromotionDTO promotion) {
        if (promotion != null) {
            promotion.setContent(sanitizeHtml(promotion.getContent()));
        }
    }

    private String sanitizeHtml(String html) {
        if (!StringUtils.hasText(html)) {
            return "";
        }
        Whitelist whitelist = Whitelist.relaxed()
                .addTags("video", "source", "figure", "figcaption", "s")
                .addAttributes("p", "class")
                .addAttributes("h1", "class")
                .addAttributes("h2", "class")
                .addAttributes("h3", "class")
                .addAttributes("ul", "class")
                .addAttributes("ol", "class")
                .addAttributes("li", "class")
                .addAttributes("blockquote", "class")
                .addAttributes("pre", "class")
                .addAttributes("span", "class")
                .addAttributes("a", "class")
                .addAttributes("img", "class", "width", "height")
                .addAttributes("video", "controls", "src", "poster", "width", "height")
                .addAttributes("source", "src", "type")
                .addProtocols("img", "src", "http", "https")
                .addProtocols("video", "src", "http", "https")
                .addProtocols("source", "src", "http", "https")
                .addProtocols("a", "href", "http", "https", "mailto");
        return Jsoup.clean(html, "", whitelist);
    }

    private User requireContentManager() {
        Long userId = CurrentUserContext.requireUserId();
        User user = userMapper.getUsersById(userId);
        if (user == null) {
            throw new BusinessException(403, "当前用户不存在");
        }
        if (!isContentManager(user)) {
            throw new BusinessException(403, "仅管理员或负责人可以发布公告和宣传信息");
        }
        return user;
    }

    private boolean isContentManager(User user) {
        if (user == null) {
            return false;
        }
        boolean admin = "ADMIN".equalsIgnoreCase(user.getRole());
        boolean manager = (StringUtils.hasText(user.getClassRole()) && !"成员".equals(user.getClassRole()))
                || (StringUtils.hasText(user.getGroupRole()) && !"成员".equals(user.getGroupRole()));
        return admin || manager;
    }

    private void requireRangeIds(NoticeDTO dto) {
        if (dto.getRangeIds() == null || dto.getRangeIds().isEmpty()) {
            throw new BusinessException(400, "请选择公告发布范围");
        }
    }

    private void validateBannerFilter(Integer isBanner) {
        if (isBanner != null && isBanner != 0 && isBanner != 1) {
            throw new BusinessException(400, "轮播筛选参数只能是0或1");
        }
    }

    private String trimToNull(String value) {
        return StringUtils.hasText(value) ? value.trim() : null;
    }

    private void publishNoticeAfterCommit(Notice notice, List<Long> receiverIds) {
        if (!TransactionSynchronizationManager.isSynchronizationActive()) {
            sendNoticeNotifications(notice, receiverIds);
            return;
        }
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCommit() {
                sendNoticeNotifications(notice, receiverIds);
            }
        });
    }

    private void sendNoticeNotifications(Notice notice, List<Long> receiverIds) {
        for (Long userId : receiverIds) {
            try {
                sendNoticeNotification(userId, notice);
            } catch (Exception e) {
                log.error("发送公告MQTT通知失败，noticeId={}, userId={}", notice.getId(), userId, e);
            }
        }
    }
}
