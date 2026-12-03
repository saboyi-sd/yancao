package com.office.yancao.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.office.yancao.dto.WorkDTO;
import com.office.yancao.entity.Work;
import com.office.yancao.entity.BrandProcessConfig;
import com.office.yancao.entity.BrandProcessVersion;
import com.office.yancao.entity.admin.ShiftSchedule;
import com.office.yancao.mapper.BrandProcessConfigMapper;
import com.office.yancao.mapper.BrandProcessVersionMapper;
import com.office.yancao.mapper.UserMapper;
import com.office.yancao.mapper.WorkMapper;
import com.office.yancao.mapper.admin.ShiftScheduleMapper;
import com.office.yancao.untils.BatchNoUtils;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.*;

@Service
@Slf4j
public class WorkService {

    private static final ObjectMapper OBJECT_MAPPER = new ObjectMapper();

    @Resource
    private WorkMapper workMapper;

    @Autowired
    private UserMapper userMapper;

    @Autowired
    private ShiftScheduleMapper shiftScheduleMapper;

    @Autowired
    private BrandProcessConfigMapper brandProcessConfigMapper;

    @Autowired
    private BrandProcessVersionMapper brandProcessVersionMapper;

    @Autowired
    private TobaccoGradeService tobaccoGradeService;

    public boolean saveWork(WorkDTO workDTO) {
        String lineCode = resolveLineCode(workDTO.getLine());
        if (!tobaccoGradeService.isGradeAllowed(workDTO.getBrand(), lineCode)) {
            throw new IllegalArgumentException("当前牌号不允许在该产线使用");
        }
        BatchNoUtils.parse(workDTO.getBatchNo());
        // ✅ 处理图片上传并转换为字符串路径
        String classes = workDTO.getClasses();

        // ✅ 创建实体对象
        Work work = new Work();
        work.setUserId(workDTO.getUserId());
        work.setClasses(classes);
        work.setLine(workDTO.getLine());
        work.setNumber(workDTO.getNumber());
        work.setBrand(workDTO.getBrand());
        work.setBatchNo(workDTO.getBatchNo());
        work.setYield(workDTO.getYield());
        work.setRemark(workDTO.getRemark());
        work.setCreateTime(LocalDateTime.now());
        List<String> images = workDTO.getImages();
        String imageStr = null;

        if (images != null && !images.isEmpty()) {
            imageStr = String.join(",", images);
        }

        work.setImages(imageStr);
        if (!(images == null) || !(work.getRemark() == null)){
            work.setIsRemark("1");
        }else {
            work.setIsRemark("0");
        }
        System.out.println(workDTO.getUserId());
        // ✅ 保存到数据库
        return workMapper.saveWork(work) > 0;
    }

    public Work getWorkById(Long id) {
        return workMapper.getWorkById(id);
    }

    public List<Work> listAllWorks() {
        return workMapper.listAllWorks();
    }

    public List<Work> listWorksByUserId(Long userId) {
        return workMapper.listWorksByUserId(userId);
    }


    public Map<String, Object> getTodayWorkOrdersByUserId(Long userId) throws JsonProcessingException {
        Map<String, Object> result = new HashMap<>();

        // 获取用户所在班级
        String userClass = getUserClass(userId);
        if (userClass.equals("管理组")){
            userClass = getClasses();
        }
        // 计算当天时间范围
        Date startTime = getStartTimeOfToday();
        Date endTime = getEndTimeOfToday();

        // 查询该班级的今日工单
        List<Work> workOrders = workMapper.selectTodayWorkByClass(userClass, startTime, endTime);


        // 为每个工单查询对应的工艺配置信息
        if (workOrders != null && !workOrders.isEmpty()) {
            for (Work work : workOrders) {
                String batchNo = work.getBatchNo();
                if (batchNo != null && !batchNo.trim().isEmpty()) {
                    try {
                        int batchIndex = BatchNoUtils.toBatchIndex(batchNo);
                        BrandProcessConfig config = brandProcessConfigMapper.selectByBatchIndex(batchNo, batchIndex);
                        if (config != null) {
                            if (config.getRemark() != null && !config.getRemark().trim().isEmpty()) {
                                work.setRemark(config.getRemark());
                            }
                            if (config.getProcessDoc() != null && !config.getProcessDoc().trim().isEmpty()) {
                                String url = extractUrlFromJsonArray(config.getProcessDoc());
                                work.setImages(url);
                            }
                        } else {
                            BrandProcessVersion version = brandProcessVersionMapper.selectByBatchIndex(batchNo, batchIndex);
                            if (version != null) {
                                if (version.getRemark() != null && !version.getRemark().trim().isEmpty()) {
                                    work.setRemark(version.getRemark());
                                }
                                if (version.getProcessDoc() != null && !version.getProcessDoc().trim().isEmpty()) {
                                    String url = extractUrlFromJsonArray(version.getProcessDoc());
                                    work.setImages(url);
                                }
                            }
                        }
                    } catch (IllegalArgumentException e) {
                        log.warn("跳过非法批次号的工艺配置查询，workId={}", work.getId());
                    }
                }
            }
        }

        // 统计今日工单总数
        int total = workMapper.countTodayWorkByClass(userClass, startTime, endTime);

        // 构建返回结果
        result.put("total", total);
        result.put("list", workOrders != null ? workOrders : Collections.emptyList());

        return result;
    }

    // 工具方法：将 LocalDateTime 转为 Date（假设使用 java.util.Date）
    private Date convertToDate(LocalDateTime localDateTime) {
        return Date.from(localDateTime.atZone(java.time.ZoneId.systemDefault()).toInstant());
    }

    private String getClasses(){

        // 获取当前时间（使用系统时间）
        LocalDateTime now = LocalDateTime.now();
        String currentShift; // 当前班次："甲班" 或 "乙班"
        Date startTime;
        Date endTime;

        LocalTime time = now.toLocalTime();
        if (time.compareTo(LocalTime.of(8, 0)) >= 0 && time.compareTo(LocalTime.of(16, 0)) < 0) {
            // 08:00 <= 当前时间 < 16:00 → 甲班
            ShiftSchedule day = shiftScheduleMapper.selectByDateAndDay(LocalDate.now(), "DAY");
            if (day.getTeam().equals("JIA")){
                currentShift = "甲班";
            }else {
                currentShift = "乙班";
            }
        } else if ((time.compareTo(LocalTime.of(16, 0)) >= 0 && time.compareTo(LocalTime.of(23, 59, 59)) <= 0)
                || (time.compareTo(LocalTime.MIDNIGHT) >= 0 && time.compareTo(LocalTime.of(1, 0)) <= 0)) {
            // 16:00 <= 当前时间 <= 23:59:59 或 00:00 <= 当前时间 <= 01:00 → 乙班
            ShiftSchedule day = shiftScheduleMapper.selectByDateAndDay(LocalDate.now(), "MID");
            if (day.getTeam().equals("JIA")){
                currentShift = "甲班";
            }else {
                currentShift = "乙班";
            }

        } else {
            currentShift = "无班次";

        }
        return currentShift;
    }

    private String resolveLineCode(String line) {
        if ("叶A".equals(line)) {
            return "LEAF_A";
        }
        if ("叶B".equals(line)) {
            return "LEAF_B";
        }
        if ("丝A".equals(line)) {
            return "SILK_A";
        }
        if ("丝B/C".equals(line)) {
            return "SILK_B_C";
        }
        throw new IllegalArgumentException("产线不正确");
    }

    private Date getStartTimeOfToday() {
        Calendar calendar = Calendar.getInstance();
        calendar.set(Calendar.HOUR_OF_DAY, 0);
        calendar.set(Calendar.MINUTE, 0);
        calendar.set(Calendar.SECOND, 0);
        calendar.set(Calendar.MILLISECOND, 0);
        return calendar.getTime();
    }

    private Date getEndTimeOfToday() {
        Calendar calendar = Calendar.getInstance();
        calendar.set(Calendar.HOUR_OF_DAY, 23);
        calendar.set(Calendar.MINUTE, 59);
        calendar.set(Calendar.SECOND, 59);
        calendar.set(Calendar.MILLISECOND, 999);
        return calendar.getTime();
    }


    public String getUserClass(Long userId) {
        // 从用户组织关系查询用户所在班组
        String userClass = userMapper.getUserClassById(userId);
        // 如果查询不到，返回默认值甲班
        return userClass != null ? userClass : "甲班";
    }

    public static String extractUrlFromJsonArray(String jsonArrayStr) {
        // 1. 校验入参：null/空字符串直接返回null
        if (jsonArrayStr == null || jsonArrayStr.trim().isEmpty()) {
            System.out.println("入参为空，无法提取URL");
            return null;
        }

        try {
            // 2. 去除首尾空格，解析JSON字符串为JsonNode
            JsonNode jsonNode = OBJECT_MAPPER.readTree(jsonArrayStr.trim());

            // 3. 校验是否为JSON数组，非数组直接返回null
            if (jsonNode == null || !jsonNode.isArray()) {
                System.out.println("输入的字符串不是合法的JSON数组");
                return null;
            }

            // 4. 校验数组是否为空
            if (jsonNode.size() == 0) {
                return null;
            }

            // 5. 获取第一个元素，校验是否为null
            JsonNode firstElement = jsonNode.get(0);
            if (firstElement == null || firstElement.isNull()) {
                System.out.println("JSON数组第一个元素为空");
                return null;
            }

            // 6. 提取URL字符串（空字符串也返回null，可根据业务调整）
            String url = firstElement.asText().trim();
            if (url.isEmpty()) {
                System.out.println("提取到的URL为空字符串");
                return null;
            }

            return url;

        } catch (JsonProcessingException e) {
            // 捕获JSON格式错误异常（如传入{}、普通文本等）
            System.out.println("JSON格式解析失败：" + e.getMessage());
            return null;
        }
    }
}
