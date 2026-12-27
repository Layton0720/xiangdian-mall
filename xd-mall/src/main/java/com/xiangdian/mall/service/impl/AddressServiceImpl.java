package com.xiangdian.mall.service.impl;

import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.xiangdian.mall.common.AuthContext;
import com.xiangdian.mall.dto.AddressDTO;
import com.xiangdian.mall.entity.Address;
import com.xiangdian.mall.mapper.AddressMapper;
import com.xiangdian.mall.service.AddressService;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class AddressServiceImpl extends ServiceImpl<AddressMapper, Address> implements AddressService {

    @Override
    public List<Address> listMine() {
        Long userId = AuthContext.requireUserId();
        return lambdaQuery().eq(Address::getUserId, userId)
                .orderByDesc(Address::getIsDefault)
                .orderByAsc(Address::getAddressId)
                .list();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Address add(AddressDTO dto) {
        Long userId = AuthContext.requireUserId();
        Address address = new Address();
        BeanUtils.copyProperties(dto, address);
        address.setUserId(userId);
        long count = count(new com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper<Address>()
                .eq(Address::getUserId, userId));
        int isDefault = dto.getIsDefault() == null ? 0 : dto.getIsDefault();
        if (isDefault == 1) {
            update(new LambdaUpdateWrapper<Address>().eq(Address::getUserId, userId)
                    .set(Address::getIsDefault, 0));
        } else if (count == 0) {
            isDefault = 1;   // 第一条地址默认设为默认地址
        }
        address.setIsDefault(isDefault);
        save(address);
        return address;
    }
}
