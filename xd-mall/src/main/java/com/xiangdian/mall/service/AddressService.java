package com.xiangdian.mall.service;

import com.xiangdian.mall.dto.AddressDTO;
import com.xiangdian.mall.entity.Address;

import java.util.List;

public interface AddressService {

    List<Address> listMine();

    Address add(AddressDTO dto);
}
