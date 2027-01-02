package com.office.yancao.mapper;

import com.office.yancao.dto.ReturnTobaccoStockBatchDTO;
import com.office.yancao.entity.ReturnTobacco;
import com.office.yancao.entity.ReturnTobaccoBox;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;
import java.util.Map;

@Mapper
public interface ReturnTobaccoMapper {

    int insert(ReturnTobacco record);

    ReturnTobacco selectById(@Param("id") Long id);

    /** App：按类型/牌号查记录（含箱子在 service 中回填） */
    List<ReturnTobacco> selectList(@Param("kind") String kind, @Param("brandId") String brandId);

    /** 管理端分页查询 */
    List<ReturnTobacco> selectPage(Map<String, Object> params);

    /** 逻辑删除 */
    int logicDelete(@Param("id") Long id);

    /** 接收库存批次（剩余箱子汇总） */
    List<ReturnTobaccoStockBatchDTO> selectStockBatches(@Param("brandId") String brandId,
                                                        @Param("boxType") String boxType);

    /** 接收库存中尚未掺兑的箱子 */
    List<ReturnTobaccoBox> selectRemainingBoxes(@Param("brandId") String brandId,
                                                @Param("boxType") String boxType,
                                                @Param("batchIds") List<String> batchIds);

    /** 没有箱明细的接收记录（历史数据补齐用） */
    List<ReturnTobacco> selectReceiveWithoutBoxes(@Param("brandId") String brandId,
                                                  @Param("boxType") String boxType);
}
