package com.xiangdian.mall.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import com.xiangdian.mall.common.Result;
import com.xiangdian.mall.dto.AddressDTO;
import com.xiangdian.mall.entity.Address;
import com.xiangdian.mall.service.AddressService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.validation.Valid;
import java.util.List;

/**
 * 收货地址（需登录）
 */
@Tag(name = "15 收货地址")
@RestController
@RequestMapping("/addresses")
@RequiredArgsConstructor
public class AddressController {

    private final AddressService addressService;

    @Operation(summary = "我的收货地址列表")
    @GetMapping
    public Result<List<Address>> list() {
        return Result.ok(addressService.listMine());
    }

    @Operation(summary = "新增收货地址")
    @PostMapping
    public Result<Address> add(@Valid @RequestBody AddressDTO dto) {
        return Result.ok(addressService.add(dto));
    }
}
