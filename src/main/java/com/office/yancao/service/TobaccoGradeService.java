package com.office.yancao.service;

import com.office.yancao.dto.TobaccoGradeDTO;
import com.office.yancao.entity.TobaccoGrade;
import com.office.yancao.mapper.TobaccoGradeMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

@Service
@RequiredArgsConstructor
public class TobaccoGradeService {

    private static final Set<String> LINE_CODES = new HashSet<>(
            Arrays.asList("LEAF_A", "LEAF_B", "SILK_A", "SILK_B_C")
    );

    private final TobaccoGradeMapper tobaccoGradeMapper;

    public List<TobaccoGrade> findAll() {
        return tobaccoGradeMapper.findAll();
    }

    public List<TobaccoGrade> findOptionsByLine(String lineCode) {
        validateLineCode(lineCode);
        return tobaccoGradeMapper.findByLineCode(lineCode);
    }

    public TobaccoGrade findById(Long id) {
        return tobaccoGradeMapper.findById(id);
    }

    public List<TobaccoGrade> findByGradeName(String gradeName) {
        return tobaccoGradeMapper.findByGradeName(gradeName);
    }

    public List<TobaccoGradeDTO> findAllWithLines() {
        List<TobaccoGrade> grades = tobaccoGradeMapper.findAll();
        List<TobaccoGradeDTO> result = new ArrayList<>();
        for (TobaccoGrade grade : grades) {
            result.add(toDTO(grade, tobaccoGradeMapper.findLineCodesByGradeId(grade.getId())));
        }
        return result;
    }

    public TobaccoGradeDTO findByIdWithLines(Long id) {
        TobaccoGrade grade = tobaccoGradeMapper.findById(id);
        if (grade == null) {
            throw new IllegalArgumentException("牌号不存在");
        }
        return toDTO(grade, tobaccoGradeMapper.findLineCodesByGradeId(id));
    }

    @Transactional(rollbackFor = Exception.class)
    public Long create(TobaccoGradeDTO dto) {
        validate(dto, null);
        TobaccoGrade grade = toEntity(dto);
        tobaccoGradeMapper.insert(grade);
        replaceLines(grade.getId(), dto.getLineCodes());
        return grade.getId();
    }

    @Transactional(rollbackFor = Exception.class)
    public void update(Long id, TobaccoGradeDTO dto) {
        if (tobaccoGradeMapper.findById(id) == null) {
            throw new IllegalArgumentException("牌号不存在");
        }
        validate(dto, id);
        TobaccoGrade grade = toEntity(dto);
        grade.setId(id);
        tobaccoGradeMapper.update(grade);
        replaceLines(id, dto.getLineCodes());
    }

    @Transactional(rollbackFor = Exception.class)
    public void delete(Long id) {
        if (tobaccoGradeMapper.findById(id) == null) {
            throw new IllegalArgumentException("牌号不存在");
        }
        tobaccoGradeMapper.deleteLinesByGradeId(id);
        tobaccoGradeMapper.deleteById(id);
    }

    public boolean isGradeAllowed(String gradeName, String lineCode) {
        if (gradeName == null || lineCode == null) {
            return false;
        }
        return tobaccoGradeMapper.countGradeLine(gradeName.trim(), lineCode) > 0;
    }

    private void replaceLines(Long gradeId, List<String> lineCodes) {
        tobaccoGradeMapper.deleteLinesByGradeId(gradeId);
        if (lineCodes != null && !lineCodes.isEmpty()) {
            tobaccoGradeMapper.batchInsertGradeLines(gradeId, lineCodes);
        }
    }

    private void validate(TobaccoGradeDTO dto, Long excludeId) {
        if (dto == null || isBlank(dto.getGradeName())) {
            throw new IllegalArgumentException("牌号名称不能为空");
        }
        if (isBlank(dto.getBatchNumber())) {
            throw new IllegalArgumentException("批次号前缀不能为空");
        }
        if (tobaccoGradeMapper.countByGradeNameExcludingId(
                dto.getGradeName().trim(),
                excludeId
        ) > 0) {
            throw new IllegalArgumentException("牌号名称已存在");
        }
        if (!isBlank(dto.getWeight())) {
            try {
                if (new BigDecimal(dto.getWeight().trim()).compareTo(BigDecimal.ZERO) <= 0) {
                    throw new IllegalArgumentException("默认重量必须大于0");
                }
            } catch (NumberFormatException e) {
                throw new IllegalArgumentException("默认重量格式不正确");
            }
        }
        if (dto.getLineCodes() == null || dto.getLineCodes().isEmpty()) {
            throw new IllegalArgumentException("至少选择一个适用产线");
        }
        Set<String> uniqueLines = new HashSet<>();
        for (String lineCode : dto.getLineCodes()) {
            validateLineCode(lineCode);
            if (!uniqueLines.add(lineCode)) {
                throw new IllegalArgumentException("适用产线不能重复");
            }
        }
    }

    private void validateLineCode(String lineCode) {
        if (!LINE_CODES.contains(lineCode)) {
            throw new IllegalArgumentException("产线编码不正确");
        }
    }

    private TobaccoGrade toEntity(TobaccoGradeDTO dto) {
        TobaccoGrade grade = new TobaccoGrade();
        grade.setGradeName(dto.getGradeName().trim());
        grade.setBatchNumber(dto.getBatchNumber() == null ? null : dto.getBatchNumber().trim());
        grade.setWeight(dto.getWeight() == null ? null : dto.getWeight().trim());
        return grade;
    }

    private TobaccoGradeDTO toDTO(TobaccoGrade grade, List<String> lineCodes) {
        TobaccoGradeDTO dto = new TobaccoGradeDTO();
        dto.setId(grade.getId());
        dto.setGradeName(grade.getGradeName());
        dto.setBatchNumber(grade.getBatchNumber());
        dto.setWeight(grade.getWeight());
        dto.setLineCodes(lineCodes);
        return dto;
    }

    private boolean isBlank(String value) {
        return value == null || value.trim().isEmpty();
    }
}
