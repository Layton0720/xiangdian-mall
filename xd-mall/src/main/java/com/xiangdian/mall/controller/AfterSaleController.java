package com.xiangdian.mall.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import com.xiangdian.mall.common.Result;
import com.xiangdian.mall.dto.AfterSaleCreateDTO;
import com.xiangdian.mall.dto.ReturnShipmentDTO;
import com.xiangdian.mall.service.AfterSaleService;
import com.xiangdian.mall.vo.AfterSaleCreateVO;
import com.xiangdian.mall.vo.ReturnShipmentVO;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.validation.Valid;

/**
 * 售后（买家端，需登录）：申请退货退款、填写退货物流
 */
@Tag(name = "12 售后（买家）")
@RestController
@RequestMapping("/after-sales")
@RequiredArgsConstructor
public class AfterSaleController {

    private final AfterSaleService afterSaleService;

    @Operation(summary = "申请售后")
    @PostMapping
    public Result<AfterSaleCreateVO> apply(@Valid @RequestBody AfterSaleCreateDTO dto) {
        return Result.ok(afterSaleService.apply(dto));
    }

    @Operation(summary = "填写退货物流")
    @PostMapping("/{afterSaleId}/return-shipment")
    public Result<ReturnShipmentVO> shipment(@PathVariable Long afterSaleId,
                                             @Valid @RequestBody ReturnShipmentDTO dto) {
        return Result.ok(afterSaleService.shipment(afterSaleId, dto));
    }
}
