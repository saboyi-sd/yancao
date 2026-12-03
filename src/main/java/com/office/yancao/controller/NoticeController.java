package com.office.yancao.controller;


import com.github.pagehelper.PageInfo;
import com.office.yancao.dto.NoticeDTO;
import com.office.yancao.dto.NoticeReqDTO;
import com.office.yancao.dto.NoticeRespDto;
import com.office.yancao.dto.PromotionDTO;
import com.office.yancao.dto.PromotionQueryDTO;
import com.office.yancao.dto.PromotionSaveDTO;
import com.office.yancao.dto.UpdatePromotionRequest;
import com.office.yancao.entity.Article;
import com.office.yancao.entity.Notice;
import com.office.yancao.entity.ReadStats;
import com.office.yancao.service.NoticeService;
import com.office.yancao.untils.Result;
import org.springframework.web.bind.annotation.*;

import javax.validation.Valid;
import java.util.List;
import java.util.Map;


@RestController
@RequestMapping("/api/notice")
public class NoticeController {

    private final NoticeService noticeService;

    public NoticeController(NoticeService noticeService) {
        this.noticeService = noticeService;
    }


    @PostMapping("/publish")
    public Result<Void> publish(@RequestBody NoticeDTO dto) {
        noticeService.publishNotice(dto);
        return Result.success();
    }


    @GetMapping("/list")
    public Result<List<NoticeRespDto>> listNotices() {
        return Result.success(noticeService.listNoticesForCurrentUser());
    }

    @GetMapping("/stats/{id}")
    public Result<ReadStats> getStats(@PathVariable Long id) {
        return Result.success(noticeService.getReadStats(id));
    }

    @GetMapping("/detail")
    public Result<Notice> getNoticeDetail(@RequestParam(value = "noticeId") Long noticeId) {
        return Result.success(noticeService.getNoticeDetail(noticeId));
    }

    @PostMapping("/markAsRead")
    public Result<Void> markAsRead(@Valid @RequestBody NoticeReqDTO noticeReqDTO) {
        noticeService.markAsRead(noticeReqDTO.getNoticeId());
        return Result.success();
    }

    @GetMapping("/unreadUsers")
    public Result<Map<String, Object>> getUnreadUsers(@RequestParam Long noticeId) {
        return Result.success(noticeService.getUnreadUsers(noticeId));
    }

    @GetMapping("/promotion/list")
    public Result<List<PromotionDTO>> listPromotion() {
        return Result.success(noticeService.listPromotions(null, null));
    }

    @GetMapping("/promotion/page")
    public Result<PageInfo<PromotionDTO>> pagePromotion(PromotionQueryDTO query) {
        return Result.success(noticeService.pagePromotions(query));
    }

    @GetMapping("/promotion/{id}")
    public Result<PromotionDTO> getPromotion(@PathVariable Long id) {
        return Result.success(noticeService.getPromotion(id));
    }

    @PostMapping("/promotion")
    public Result<Long> createPromotion(@Valid @RequestBody PromotionSaveDTO dto) {
        return Result.success(noticeService.createPromotion(dto));
    }

    @PutMapping("/promotion/{id}")
    public Result<Void> updatePromotion(@PathVariable Long id,
                                        @Valid @RequestBody PromotionSaveDTO dto) {
        noticeService.updatePromotion(id, dto);
        return Result.success();
    }

    @PutMapping("/promotion/{id}/banner")
    public Result<Void> updatePromotionBanner(@PathVariable Long id,
                                              @RequestBody UpdatePromotionRequest request) {
        noticeService.updatePromotionBanner(id,
                request == null ? null : request.getIsBanner());
        return Result.success();
    }

    @DeleteMapping("/promotion/{id}")
    public Result<Void> deletePromotion(@PathVariable Long id) {
        noticeService.deletePromotion(id);
        return Result.success();
    }

    @PutMapping("/updatePromotion")
    public Result<Void> updatePromotion(@RequestBody UpdatePromotionRequest request) {
        noticeService.updatePromotionBanner(request.getArticleId(), request.getIsBanner());
        return Result.success();
    }


    /**
     * 保存内容
     */
    @PostMapping("/save")
    public Result<Long> saveContent(@RequestBody Article article) {
        PromotionSaveDTO dto = new PromotionSaveDTO();
        dto.setTitle(article.getTitle());
        dto.setContent(article.getContent());
        dto.setText(article.getText());
        dto.setCoverImage(article.getCoverImage());
        dto.setCoverImages(article.getCoverImages());
        dto.setType(article.getType());
        dto.setImageCount(article.getImageCount());
        dto.setIsBanner(Integer.valueOf(1).equals(article.getIsBanner()));
        return Result.success(noticeService.createPromotion(dto));
    }

    //获取轮播图接口
    @GetMapping("/getArticleBanner")
    public Result<List<PromotionDTO>> getArticleBanner() {
        return Result.success(noticeService.getArticleBanner());
    }

    //获取轮播图接口
    @GetMapping("/getArticleDetail")
    public Result<PromotionDTO> getArticleDetail(@RequestParam("id") Long id) {
        return Result.success(noticeService.getArticleDetail(id));
    }
}
