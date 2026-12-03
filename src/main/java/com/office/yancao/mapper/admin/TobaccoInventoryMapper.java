package com.office.yancao.mapper.admin;

import com.office.yancao.entity.admin.TobaccoInventory;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.time.LocalDate;
import java.util.List;

@Mapper
public interface TobaccoInventoryMapper {

    // 插入一条数据
    int insert(TobaccoInventory record);

    int countByDateShiftClass(@Param("date") LocalDate date,
                              @Param("shift") String shift,
                              @Param("classId") Long classId);

    int countByDateShiftClassExcludingId(@Param("date") LocalDate date,
                                         @Param("shift") String shift,
                                         @Param("classId") Long classId,
                                         @Param("excludeId") Long excludeId);

    List<TobaccoInventory> selectRecentTwentyDaysData();

    TobaccoInventory selectDailySummaryRecentTwentyDays();

    TobaccoInventory selectByInventory();

    TobaccoInventory selectByIdForUpdate(@Param("id") Long id);

    List<TobaccoInventory> selectAllForUpdate();

    int update(TobaccoInventory record);

    int updateBalances(@Param("id") Long id,
                       @Param("leftoverLarge") Integer leftoverLarge,
                       @Param("leftoverSmall") Integer leftoverSmall,
                       @Param("shellBalanceLarge") Integer shellBalanceLarge,
                       @Param("shellBalanceSmall") Integer shellBalanceSmall,
                       @Param("updatedBy") String updatedBy);

    int deleteById(@Param("id") Long id);

    TobaccoInventory selectByDateShiftClass(@Param("classId") Long classId,
                                            @Param("date") LocalDate date,
                                            @Param("shift") String shift);

    TobaccoInventory selectPreviousRecord(@Param("date") LocalDate date,
                                          @Param("shift") String shift);
}
