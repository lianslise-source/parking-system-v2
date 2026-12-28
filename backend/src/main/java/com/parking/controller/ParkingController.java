package com.parking.controller;

import com.parking.common.Result;
import com.parking.service.ParkingService;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api")
public class ParkingController {
    private final ParkingService service;

    public ParkingController(ParkingService service) {
        this.service = service;
    }

    @GetMapping("/spaces")
    public Result spaces() {
        return Result.ok("查询成功", service.listSpaces());
    }

    @PostMapping("/spaces")
    public Result addSpace(@RequestBody Map<String, String> body) {
        return Result.ok("新增成功", service.addSpace(body.get("spaceNo")));
    }

    @DeleteMapping("/spaces/{id}")
    public Result deleteSpace(@PathVariable Long id) {
        service.deleteSpace(id);
        return Result.ok("删除成功", null);
    }

    @PostMapping("/entry")
    public Result entry(@RequestBody Map<String, Object> body) {
        String plateNo = String.valueOf(body.get("plateNo"));
        Long spaceId = Long.valueOf(String.valueOf(body.get("spaceId")));
        String entryTime = body.get("entryTime") == null ? "" : String.valueOf(body.get("entryTime"));
        return Result.ok("入场登记成功", service.entry(plateNo, spaceId, entryTime));
    }

    @PostMapping("/exit")
    public Result exit(@RequestBody Map<String, Object> body) {
        Long recordId = Long.valueOf(String.valueOf(body.get("recordId")));
        double unitPrice = Double.parseDouble(String.valueOf(body.get("unitPrice")));
        return Result.ok("出场计费完成", service.exit(recordId, unitPrice));
    }

    @GetMapping("/records")
    public Result records(@RequestParam(required = false) String plateNo) {
        return Result.ok("查询成功", service.listRecords(plateNo));
    }

    @GetMapping("/records/in-park")
    public Result inPark() {
        return Result.ok("查询成功", service.listInPark());
    }

    @GetMapping("/records/sorted")
    public Result sorted() {
        return Result.ok("查询成功", service.sortedByDuration());
    }

    @DeleteMapping("/records/{id}")
    public Result deleteRecord(@PathVariable Long id) {
        service.deleteRecord(id);
        return Result.ok("删除成功", null);
    }

    @GetMapping("/stats/today")
    public Result stats() {
        return Result.ok("统计成功", service.todayStats());
    }
}
