package com.office.yancao.mapper;

import com.office.yancao.dto.BoxRecordListDTO;
import com.office.yancao.entity.DailyShiftRecord;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

@Mapper
public interface DailyShiftRecordMapper {

    int insert(DailyShiftRecord record);

    // 查询上一次的余量
    DailyShiftRecord selectLatestBefore(@Param("beforeDate") LocalDateTime beforeDate);

    DailyShiftRecord selectLatestOnOrBeforeDate(@Param("date") LocalDate date);

    DailyShiftRecord selectByDateAndClass(@Param("date") LocalDate date,
                                          @Param("classes") String classes);

    DailyShiftRecord selectLatestGlobalBeforeRecord(@Param("date") LocalDate date,
                                                    @Param("excludeId") Long excludeId);

    DailyShiftRecord selectTargetDate(@Param("targetDate") LocalDateTime targetDate);

    DailyShiftRecord selectById(@Param("id") Long id);

    DailyShiftRecord selectTargetDateAndClass(@Param("targetDate") LocalDate targetDate,
                                              @Param("classes") String classes);

    DailyShiftRecord selectLatestBeforeAndClass(@Param("beforeDate") LocalDate beforeDate,
                                                @Param("classes") String classes);

    List<DailyShiftRecord> selectByDate(LocalDate date);

    List<DailyShiftRecord> selectByClassOrderByDate(@Param("classes") String classes);

    List<DailyShiftRecord> selectAllOrderByDate();

    int update(DailyShiftRecord record);

    int updateBalances(DailyShiftRecord record);

    int deleteById(@Param("id") Long id);

    // 查询箱皮结算记录（支持条件筛选，分页由PageHelper自动处理）
    List<BoxRecordListDTO> selectBoxSettlementRecords(@Param("classes") String classes,
                                                      @Param("startDate") LocalDate startDate,
                                                      @Param("endDate") LocalDate endDate);

    // 查询箱皮结算记录总数（用于分页）
    int selectBoxSettlementRecordsCount(@Param("classes") String classes,
                                       @Param("startDate") LocalDate startDate,
                                       @Param("endDate") LocalDate endDate);

}
