package com.office.yancao.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.github.pagehelper.PageHelper;
import com.github.pagehelper.PageInfo;
import com.office.yancao.entity.ExamAnswerRecord;
import com.office.yancao.entity.ExamPaper;
import com.office.yancao.entity.ExamQuestion;
import com.office.yancao.mapper.ExamAnswerRecordMapper;
import com.office.yancao.mapper.ExamPaperMapper;
import com.office.yancao.mapper.ExamQuestionMapper;
import com.office.yancao.untils.CurrentUserContext;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class ExamPaperService {

    private static final List<String> LEVEL_NAMES =
            Arrays.asList("", "一级", "二级", "三级", "四级", "五级");
    private static final String TYPE_QUESTION = "QUESTION";
    private static final String TYPE_IMAGE = "IMAGE";
    private static final ObjectMapper OBJECT_MAPPER = new ObjectMapper();

    private final ExamPaperMapper examPaperMapper;
    private final ExamQuestionMapper examQuestionMapper;
    private final ExamAnswerRecordMapper answerRecordMapper;

    /** 管理端分页查询试卷 */
    public PageInfo<ExamPaper> page(Integer level, Integer status, int pageNum, int pageSize) {
        PageHelper.startPage(pageNum, pageSize);
        List<ExamPaper> list = examPaperMapper.selectList(level, status);
        return new PageInfo<>(list);
    }

    public ExamPaper getById(Long id) {
        ExamPaper paper = examPaperMapper.selectById(id);
        if (paper == null) {
            throw new IllegalArgumentException("试卷不存在");
        }
        return paper;
    }

    /** App：一级~五级试卷概况，每个等级可能同时有逐题卷和图片卷 */
    public List<Map<String, Object>> levelSummary() {
        List<Map<String, Object>> result = new ArrayList<>();
        for (int level = 1; level <= 5; level++) {
            List<Map<String, Object>> papers = new ArrayList<>();
            for (ExamPaper paper : examPaperMapper.selectByLevel(level)) {
                Map<String, Object> row = new LinkedHashMap<>();
                row.put("id", paper.getId());
                row.put("title", paper.getTitle());
                row.put("paperType", paper.getPaperType());
                row.put("passScore", paper.getPassScore() == null ? 60 : paper.getPassScore());
                row.put("count", TYPE_IMAGE.equals(paper.getPaperType())
                        ? (paper.getQuestionCount() == null ? 0 : paper.getQuestionCount())
                        : examQuestionMapper.countByLevel(level));
                papers.add(row);
            }
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("level", level);
            item.put("papers", papers);
            result.add(item);
        }
        return result;
    }

    /** App：按等级 + 作答方式获取试卷详情（逐题卷带题目，图片卷只给图片和题量） */
    public Map<String, Object> paperDetail(Integer level, String paperType) {
        if (level == null || level < 1 || level > 5) {
            throw new IllegalArgumentException("考试等级不正确");
        }
        ExamPaper paper = isBlank(paperType)
                ? firstPaper(level)
                : examPaperMapper.selectByLevelAndType(level, paperType.trim().toUpperCase());
        if (paper == null) {
            throw new IllegalArgumentException("该等级暂未配置试卷");
        }
        Map<String, Object> detail = new LinkedHashMap<>();
        detail.put("id", paper.getId());
        detail.put("title", paper.getTitle());
        detail.put("level", paper.getLevel());
        detail.put("paperType", paper.getPaperType());
        detail.put("passScore", paper.getPassScore() == null ? 60 : paper.getPassScore());
        if (TYPE_IMAGE.equals(paper.getPaperType())) {
            detail.put("imageUrl", paper.getImageUrl());
            detail.put("questionCount", paper.getQuestionCount() == null ? 0 : paper.getQuestionCount());
            // 下发每题题型（不返回标准答案，避免泄题）
            List<Map<String, Object>> questionTypes = new ArrayList<>();
            for (Map<String, Object> config : parseQuestionConfig(paper.getAnswerKey())) {
                Map<String, Object> row = new LinkedHashMap<>();
                row.put("no", config.get("no"));
                row.put("type", config.get("type"));
                questionTypes.add(row);
            }
            detail.put("questions", questionTypes);
        } else {
            List<ExamQuestion> questions = examQuestionMapper.selectByLevel(level);
            detail.put("questionCount", questions.size());
            detail.put("questions", questions);
        }
        return detail;
    }

    private ExamPaper firstPaper(Integer level) {
        List<ExamPaper> papers = examPaperMapper.selectByLevel(level);
        return papers.isEmpty() ? null : papers.get(0);
    }

    /** App：图片试卷交卷判分 */
    public Map<String, Object> grade(Long paperId, Map<String, String> answers) {
        ExamPaper paper = paperId == null ? null : examPaperMapper.selectById(paperId);
        if (paper == null) {
            throw new IllegalArgumentException("试卷不存在");
        }
        if (!TYPE_IMAGE.equals(paper.getPaperType())) {
            throw new IllegalArgumentException("该试卷为逐题作答，无需提交判分");
        }
        // 仅对已设置标准答案的选择题自动判分，简答题与未设置答案的题不计入
        List<Map<String, Object>> allConfigs = parseQuestionConfig(paper.getAnswerKey());
        if (allConfigs.isEmpty()) {
            throw new IllegalArgumentException("试卷答案未配置，请联系管理员");
        }
        List<Map<String, Object>> gradable = new ArrayList<>();
        for (Map<String, Object> config : allConfigs) {
            String type = String.valueOf(config.get("type"));
            String standard = String.valueOf(config.get("answer"));
            if ("CHOICE".equals(type) && !standard.isEmpty()) {
                gradable.add(config);
            }
        }
        int total = gradable.size();
        int correct = 0;
        List<Map<String, Object>> details = new ArrayList<>();
        for (Map<String, Object> config : gradable) {
            Integer no = (Integer) config.get("no");
            String standard = String.valueOf(config.get("answer"));
            String picked = normalize(answers == null ? null : answers.get(String.valueOf(no)));
            boolean right = !picked.isEmpty() && picked.equals(standard);
            if (right) {
                correct++;
            }
            Map<String, Object> row = new LinkedHashMap<>();
            row.put("no", no);
            row.put("correct", right);
            row.put("answer", standard);
            details.add(row);
        }
        int passScore = paper.getPassScore() == null ? 60 : paper.getPassScore();
        int score = total == 0 ? 0 : Math.round(correct * 100f / total);
        boolean passed = total > 0 && score >= passScore;

        // 保存作答记录（含简答题图片/文字，供人工阅卷追溯）
        saveAnswerRecord(paper, answers, score, correct, total, passed ? 1 : 0);

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("paperId", paper.getId());
        result.put("score", score);
        result.put("correct", correct);
        result.put("total", total);
        result.put("passScore", passScore);
        result.put("passed", passed);
        result.put("details", details);
        return result;
    }

    /** 保存一次作答记录，answers 原样存 JSON */
    private void saveAnswerRecord(ExamPaper paper, Map<String, String> answers,
                                  int score, int correct, int total, int passed) {
        try {
            ExamAnswerRecord record = new ExamAnswerRecord();
            record.setPaperId(paper.getId());
            record.setLevel(paper.getLevel());
            record.setUserId(CurrentUserContext.getUserId());
            record.setAnswers(OBJECT_MAPPER.writeValueAsString(answers == null ? new LinkedHashMap<>() : answers));
            record.setScore(score);
            record.setCorrect(correct);
            record.setTotal(total);
            record.setPassed(passed);
            answerRecordMapper.insert(record);
        } catch (Exception ignored) {
            // 作答记录保存失败不影响判分结果返回
        }
    }

    @Transactional(rollbackFor = Exception.class)
    public Long create(ExamPaper paper) {
        validate(paper);
        ExamPaper exist = examPaperMapper.selectByLevelAndTypeIgnoreStatus(paper.getLevel(), paper.getPaperType());
        if (exist != null) {
            throw new IllegalArgumentException(LEVEL_NAMES.get(paper.getLevel()) + typeLabel(paper.getPaperType())
                    + "已存在，请直接编辑");
        }
        examPaperMapper.insert(paper);
        return paper.getId();
    }

    @Transactional(rollbackFor = Exception.class)
    public void update(Long id, ExamPaper paper) {
        if (examPaperMapper.selectById(id) == null) {
            throw new IllegalArgumentException("试卷不存在");
        }
        validate(paper);
        ExamPaper same = examPaperMapper.selectByLevelAndTypeIgnoreStatus(paper.getLevel(), paper.getPaperType());
        if (same != null && !same.getId().equals(id)) {
            throw new IllegalArgumentException(LEVEL_NAMES.get(paper.getLevel()) + typeLabel(paper.getPaperType())
                    + "已存在，请直接编辑");
        }
        paper.setId(id);
        examPaperMapper.update(paper);
    }

    @Transactional(rollbackFor = Exception.class)
    public void delete(Long id) {
        if (examPaperMapper.selectById(id) == null) {
            throw new IllegalArgumentException("试卷不存在");
        }
        examPaperMapper.deleteById(id);
    }

    /** 解析答案串，如 1:A,2:B,3:C（旧格式，仅选择题） */
    private Map<Integer, String> parseAnswerKey(String answerKey) {
        Map<Integer, String> map = new LinkedHashMap<>();
        if (answerKey == null) {
            return map;
        }
        for (String part : answerKey.split("[,;\\n]")) {
            String text = part.trim();
            if (text.isEmpty()) {
                continue;
            }
            int split = text.indexOf(':');
            if (split <= 0) {
                split = text.indexOf('：');
            }
            if (split <= 0) {
                continue;
            }
            try {
                int no = Integer.parseInt(text.substring(0, split).trim());
                String answer = normalize(text.substring(split + 1));
                if (no > 0 && !answer.isEmpty()) {
                    map.put(no, answer);
                }
            } catch (NumberFormatException ignored) {
                // 忽略格式不正确的片段
            }
        }
        return map;
    }

    /**
     * 解析题目配置：支持新 JSON 格式（含选择题/简答题）与旧的 1:A,2:B 格式。
     * JSON 示例：[{"no":1,"type":"CHOICE","answer":"A"},{"no":2,"type":"ESSAY","text":"...","imageUrl":"..."}]
     */
    private List<Map<String, Object>> parseQuestionConfig(String answerKey) {
        List<Map<String, Object>> configs = new ArrayList<>();
        if (isBlank(answerKey)) {
            return configs;
        }
        String text = answerKey.trim();
        if (text.startsWith("[")) {
            try {
                JsonNode array = OBJECT_MAPPER.readTree(text);
                if (array != null && array.isArray()) {
                    for (JsonNode node : array) {
                        int no = node.path("no").asInt(0);
                        if (no <= 0) {
                            continue;
                        }
                        Map<String, Object> row = new LinkedHashMap<>();
                        row.put("no", no);
                        row.put("type", "ESSAY".equalsIgnoreCase(node.path("type").asText()) ? "ESSAY" : "CHOICE");
                        row.put("answer", normalize(node.path("answer").asText("")));
                        row.put("text", node.path("text").asText(""));
                        row.put("imageUrl", node.path("imageUrl").asText(""));
                        configs.add(row);
                    }
                    return configs;
                }
            } catch (Exception ignored) {
                // JSON 解析失败时退化为旧格式处理
            }
        }
        parseAnswerKey(answerKey).forEach((no, answer) -> {
            Map<String, Object> row = new LinkedHashMap<>();
            row.put("no", no);
            row.put("type", "CHOICE");
            row.put("answer", answer);
            row.put("text", "");
            row.put("imageUrl", "");
            configs.add(row);
        });
        return configs;
    }

    private String normalize(String answer) {
        if (answer == null) {
            return "";
        }
        return answer.trim().toUpperCase().replace(" ", "").replace("，", ",");
    }

    private void validate(ExamPaper paper) {
        if (paper == null) {
            throw new IllegalArgumentException("试卷信息不能为空");
        }
        if (paper.getLevel() == null || paper.getLevel() < 1 || paper.getLevel() > 5) {
            throw new IllegalArgumentException("等级只能是一级~五级");
        }
        if (isBlank(paper.getTitle())) {
            paper.setTitle(LEVEL_NAMES.get(paper.getLevel()) + "考试");
        }
        if (isBlank(paper.getPaperType())) {
            paper.setPaperType(TYPE_QUESTION);
        }
        if (!TYPE_QUESTION.equals(paper.getPaperType()) && !TYPE_IMAGE.equals(paper.getPaperType())) {
            throw new IllegalArgumentException("试卷类型不正确");
        }
        paper.setStatus(paper.getStatus() == null ? 1 : paper.getStatus());
        if (paper.getPassScore() == null || paper.getPassScore() <= 0) {
            paper.setPassScore(60);
        }
        if (TYPE_IMAGE.equals(paper.getPaperType())) {
            if (isBlank(paper.getImageUrl())) {
                throw new IllegalArgumentException("请上传试卷图片");
            }
            // 答案允许留空（简答题/暂未确定答案），题量缺失时按配置条数兜底
            List<Map<String, Object>> configs = parseQuestionConfig(paper.getAnswerKey());
            if (paper.getQuestionCount() == null || paper.getQuestionCount() <= 0) {
                paper.setQuestionCount(configs.size());
            }
        } else {
            paper.setImageUrl(null);
            paper.setAnswerKey(null);
            paper.setQuestionCount(examQuestionMapper.countByLevel(paper.getLevel()));
        }
    }

    private boolean isBlank(String value) {
        return value == null || value.trim().isEmpty();
    }

    private String typeLabel(String paperType) {
        return TYPE_IMAGE.equals(paperType) ? "图片卷" : "逐题卷";
    }
}
