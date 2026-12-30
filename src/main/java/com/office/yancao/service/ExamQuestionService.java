package com.office.yancao.service;

import com.github.pagehelper.PageHelper;
import com.github.pagehelper.PageInfo;
import com.office.yancao.entity.ExamQuestion;
import com.office.yancao.mapper.ExamQuestionMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

@Service
@RequiredArgsConstructor
public class ExamQuestionService {

    private static final Set<String> QUESTION_TYPES = new HashSet<>(
            Arrays.asList("SINGLE", "MULTI", "JUDGE")
    );

    private final ExamQuestionMapper examQuestionMapper;

    /** 管理端分页查询 */
    public PageInfo<ExamQuestion> page(String category, Integer level, String keyword,
                                       Integer status, int pageNum, int pageSize) {
        PageHelper.startPage(pageNum, pageSize);
        List<ExamQuestion> list = examQuestionMapper.selectPage(category, level, keyword, status);
        return new PageInfo<>(list);
    }

    public ExamQuestion getById(Long id) {
        ExamQuestion question = examQuestionMapper.selectById(id);
        if (question == null) {
            throw new IllegalArgumentException("题目不存在");
        }
        return question;
    }

    /**
     * 每日一练：按当天日期作为随机种子抽取题目，
     * 同一天内多次请求返回同一套题，保证练习连续性。
     */
    public List<ExamQuestion> dailyQuestions(Integer count, String category) {
        int limit = (count == null || count <= 0) ? 5 : Math.min(count, 20);
        long seed = Long.parseLong(LocalDate.now().format(DateTimeFormatter.BASIC_ISO_DATE));
        return examQuestionMapper.selectRandom(seed, category, limit);
    }

    public List<String> listCategories() {
        return examQuestionMapper.selectCategories();
    }

    @Transactional(rollbackFor = Exception.class)
    public Long create(ExamQuestion question) {
        validate(question);
        question.setStatus(question.getStatus() == null ? 1 : question.getStatus());
        question.setDifficulty(question.getDifficulty() == null ? 2 : question.getDifficulty());
        question.setLevel(question.getLevel() == null ? 0 : question.getLevel());
        examQuestionMapper.insert(question);
        return question.getId();
    }

    @Transactional(rollbackFor = Exception.class)
    public void update(Long id, ExamQuestion question) {
        if (examQuestionMapper.selectById(id) == null) {
            throw new IllegalArgumentException("题目不存在");
        }
        validate(question);
        question.setId(id);
        if (question.getStatus() == null) {
            question.setStatus(1);
        }
        if (question.getDifficulty() == null) {
            question.setDifficulty(2);
        }
        if (question.getLevel() == null) {
            question.setLevel(0);
        }
        examQuestionMapper.update(question);
    }

    @Transactional(rollbackFor = Exception.class)
    public void delete(Long id) {
        if (examQuestionMapper.selectById(id) == null) {
            throw new IllegalArgumentException("题目不存在");
        }
        examQuestionMapper.softDelete(id);
    }

    private void validate(ExamQuestion question) {
        if (question == null) {
            throw new IllegalArgumentException("题目信息不能为空");
        }
        if (isBlank(question.getQuestionTitle())) {
            throw new IllegalArgumentException("题干不能为空");
        }
        if (isBlank(question.getAnswer())) {
            throw new IllegalArgumentException("正确答案不能为空");
        }
        question.setAnswer(question.getAnswer().trim().toUpperCase());
        if (question.getQuestionType() == null || isBlank(question.getQuestionType())) {
            question.setQuestionType("SINGLE");
        }
        if (!QUESTION_TYPES.contains(question.getQuestionType())) {
            throw new IllegalArgumentException("题型不正确");
        }
        if (isBlank(question.getCategory())) {
            question.setCategory("烟草知识");
        }
        if (question.getLevel() != null && (question.getLevel() < 0 || question.getLevel() > 5)) {
            throw new IllegalArgumentException("等级只能是0~5");
        }
    }

    private boolean isBlank(String value) {
        return value == null || value.trim().isEmpty();
    }
}
