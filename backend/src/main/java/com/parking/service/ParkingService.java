package com.parking.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.parking.entity.ParkingRecord;
import com.parking.entity.ParkingSpace;
import com.parking.mapper.ParkingRecordMapper;
import com.parking.mapper.ParkingSpaceMapper;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.time.temporal.ChronoUnit;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
public class ParkingService {
    private static final DateTimeFormatter FORMAT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");
    private static final DateTimeFormatter FORMAT_FLEX = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm[:ss]");

    private final ParkingRecordMapper recordMapper;
    private final ParkingSpaceMapper spaceMapper;

    public ParkingService(ParkingRecordMapper recordMapper, ParkingSpaceMapper spaceMapper) {
        this.recordMapper = recordMapper;
        this.spaceMapper = spaceMapper;
    }

    public List<ParkingSpace> listSpaces() {
        return spaceMapper.selectList(null);
    }

    public ParkingSpace addSpace(String spaceNo) {
        String no = normalizeNo(spaceNo);
        if (no.isBlank()) {
            throw new IllegalArgumentException("车位号不能为空");
        }
        Long count = spaceMapper.selectCount(new LambdaQueryWrapper<ParkingSpace>()
                .eq(ParkingSpace::getSpaceNo, no));
        if (count > 0) {
            throw new IllegalArgumentException("车位号已存在");
        }
        ParkingSpace space = new ParkingSpace();
        space.setSpaceNo(no);
        space.setStatus(0);
        spaceMapper.insert(space);
        return space;
    }

    public void deleteSpace(Long id) {
        ParkingSpace space = spaceMapper.selectById(id);
        if (space == null) {
            throw new IllegalArgumentException("车位不存在");
        }
        if (space.getStatus() == 1) {
            throw new IllegalArgumentException("车位被占用，不能删除");
        }
        spaceMapper.deleteById(id);
    }

    public ParkingRecord entry(String plateNo, Long spaceId, String entryTime) {
        String plate = normalizePlate(plateNo);
        if (!isValidPlate(plate)) {
            throw new IllegalArgumentException("车牌号格式不正确");
        }
        Long inPark = recordMapper.selectCount(new LambdaQueryWrapper<ParkingRecord>()
                .eq(ParkingRecord::getPlateNo, plate)
                .eq(ParkingRecord::getStatus, 0));
        if (inPark > 0) {
            throw new IllegalArgumentException("该车牌号的车辆已在场内");
        }
        ParkingSpace space = spaceMapper.selectById(spaceId);
        if (space == null || space.getStatus() == 1) {
            throw new IllegalArgumentException("车位不存在或已被占用");
        }
        String time = entryTime == null || entryTime.isBlank()
                ? LocalDateTime.now().format(FORMAT)
                : parseTime(entryTime);

        ParkingRecord record = new ParkingRecord();
        record.setPlateNo(plate);
        record.setSpaceId(spaceId);
        record.setEntryTime(time);
        record.setDurationMinutes(0);
        record.setUnitPrice(0.0);
        record.setFee(0.0);
        record.setStatus(0);
        recordMapper.insert(record);

        space.setStatus(1);
        spaceMapper.updateById(space);
        return record;
    }

    public ParkingRecord exit(Long recordId, double unitPrice) {
        if (unitPrice <= 0) {
            throw new IllegalArgumentException("单价必须大于0");
        }
        ParkingRecord record = recordMapper.selectById(recordId);
        if (record == null || record.getStatus() == 1) {
            throw new IllegalArgumentException("记录不存在或车辆已出场");
        }
        LocalDateTime start = LocalDateTime.parse(record.getEntryTime(), FORMAT_FLEX);
        LocalDateTime end = LocalDateTime.now();
        long minutes = Math.max(1, ChronoUnit.MINUTES.between(start, end));
        int hours = (int) Math.ceil(minutes / 60.0);
        BigDecimal fee = BigDecimal.valueOf(unitPrice)
                .multiply(BigDecimal.valueOf(hours))
                .setScale(2, RoundingMode.HALF_UP);

        record.setExitTime(end.format(FORMAT));
        record.setDurationMinutes((int) minutes);
        record.setUnitPrice(round2(unitPrice));
        record.setFee(fee.doubleValue());
        record.setStatus(1);
        recordMapper.updateById(record);

        ParkingSpace space = spaceMapper.selectById(record.getSpaceId());
        if (space != null) {
            space.setStatus(0);
            spaceMapper.updateById(space);
        }
        return record;
    }

    public List<ParkingRecord> listRecords(String plateNo) {
        LambdaQueryWrapper<ParkingRecord> wrapper = new LambdaQueryWrapper<>();
        if (plateNo != null && !plateNo.isBlank()) {
            wrapper.like(ParkingRecord::getPlateNo, normalizePlate(plateNo));
        }
        wrapper.orderByDesc(ParkingRecord::getId);
        return fillSpaceNo(recordMapper.selectList(wrapper));
    }

    public List<ParkingRecord> listInPark() {
        List<ParkingRecord> list = recordMapper.selectList(new LambdaQueryWrapper<ParkingRecord>()
                .eq(ParkingRecord::getStatus, 0)
                .orderByDesc(ParkingRecord::getId));
        return fillSpaceNo(list);
    }

    public List<ParkingRecord> sortedByDuration() {
        List<ParkingRecord> list = recordMapper.selectList(null);
        list.sort(Comparator.comparingInt(r -> r.getDurationMinutes() == null ? 0 : r.getDurationMinutes()));
        Collections.reverse(list);
        return fillSpaceNo(list);
    }

    public void deleteRecord(Long id) {
        ParkingRecord record = recordMapper.selectById(id);
        if (record == null) {
            throw new IllegalArgumentException("记录不存在");
        }
        if (record.getStatus() == 0) {
            ParkingSpace space = spaceMapper.selectById(record.getSpaceId());
            if (space != null) {
                space.setStatus(0);
                spaceMapper.updateById(space);
            }
        }
        recordMapper.deleteById(id);
    }

    public Map<String, Object> todayStats() {
        String today = LocalDate.now().toString();
        double sum = 0;
        for (ParkingRecord r : recordMapper.selectList(null)) {
            if (r.getStatus() == 1 && r.getExitTime() != null && r.getExitTime().startsWith(today)) {
                sum += r.getFee() == null ? 0 : r.getFee();
            }
        }
        long total = spaceMapper.selectCount(null);
        long free = spaceMapper.selectCount(new LambdaQueryWrapper<ParkingSpace>().eq(ParkingSpace::getStatus, 0));
        long inPark = recordMapper.selectCount(new LambdaQueryWrapper<ParkingRecord>().eq(ParkingRecord::getStatus, 0));
        Map<String, Object> stats = new HashMap<>();
        stats.put("todaySum", round2(sum));
        stats.put("inParkCount", inPark);
        stats.put("freeCount", free);
        stats.put("totalCount", total);
        return stats;
    }

    private List<ParkingRecord> fillSpaceNo(List<ParkingRecord> list) {
        Map<Long, String> spaceNames = new HashMap<>();
        for (ParkingSpace s : spaceMapper.selectList(null)) {
            spaceNames.put(s.getId(), s.getSpaceNo());
        }
        for (ParkingRecord r : list) {
            r.setSpaceNo(spaceNames.getOrDefault(r.getSpaceId(), "-"));
        }
        return list;
    }

    private String normalizePlate(String plateNo) {
        return plateNo == null ? "" : plateNo.trim().toUpperCase();
    }

    private String normalizeNo(String spaceNo) {
        return spaceNo == null ? "" : spaceNo.trim().toUpperCase();
    }

    private boolean isValidPlate(String plate) {
        return plate.matches("[\\u4e00-\\u9fa5A-Z0-9]{5,8}");
    }

    private String parseTime(String time) {
        try {
            return LocalDateTime.parse(time.trim(), FORMAT).format(FORMAT);
        } catch (DateTimeParseException e) {
            throw new IllegalArgumentException("入场时间格式应为 yyyy-MM-dd HH:mm");
        }
    }

    private double round2(double value) {
        return Math.round(value * 100.0) / 100.0;
    }
}
