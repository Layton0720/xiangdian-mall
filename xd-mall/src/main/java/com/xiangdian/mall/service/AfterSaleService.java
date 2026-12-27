package com.xiangdian.mall.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.xiangdian.mall.common.PageResult;
import com.xiangdian.mall.dto.AfterSaleCreateDTO;
import com.xiangdian.mall.dto.AgreeReturnDTO;
import com.xiangdian.mall.dto.ConfirmRefundDTO;
import com.xiangdian.mall.dto.ReturnShipmentDTO;
import com.xiangdian.mall.entity.AfterSale;
import com.xiangdian.mall.vo.AfterSaleCreateVO;
import com.xiangdian.mall.vo.AfterSaleDetailVO;
import com.xiangdian.mall.vo.AgreeReturnVO;
import com.xiangdian.mall.vo.ConfirmRefundVO;
import com.xiangdian.mall.vo.ReturnShipmentVO;
import com.xiangdian.mall.vo.SellerAfterSaleVO;

public interface AfterSaleService extends IService<AfterSale> {

    /** 买家申请退货退款（超期直接驳回并返回 42201） */
    AfterSaleCreateVO apply(AfterSaleCreateDTO dto);

    /** 卖家售后列表：按状态分页 */
    PageResult<SellerAfterSaleVO> sellerPage(String status, int page, int size);

    /** 卖家查看售后详情 */
    AfterSaleDetailVO sellerDetail(Long afterSaleId);

    /** 卖家同意退货 */
    AgreeReturnVO agreeReturn(Long afterSaleId, AgreeReturnDTO dto);

    /** 买家填写退货物流 */
    ReturnShipmentVO shipment(Long afterSaleId, ReturnShipmentDTO dto);

    /** 卖家确认收货并退款 */
    ConfirmRefundVO confirmRefund(Long afterSaleId, ConfirmRefundDTO dto);
}
