package com.hsbc.demo.module.wealth.mapper;

import com.hsbc.demo.module.wealth.entity.WealthHolding;
import com.hsbc.demo.module.wealth.entity.WealthProduct;
import java.util.List;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Options;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

/** 理财产品与持仓数据访问。 */
@Mapper
public interface WealthMapper {

    @Select("SELECT * FROM wealth_product WHERE status = 'ON_SALE' ORDER BY id")
    List<WealthProduct> selectOnSaleProducts();

    @Select("SELECT * FROM wealth_product WHERE id = #{id}")
    WealthProduct selectProductById(@Param("id") Long id);

    @Select("SELECT * FROM wealth_holding WHERE user_id = #{userId} ORDER BY purchase_time DESC")
    List<WealthHolding> selectHoldingsByUserId(@Param("userId") Long userId);

    @Select("SELECT * FROM wealth_holding WHERE id = #{id}")
    WealthHolding selectHoldingById(@Param("id") Long id);

    @Insert("INSERT INTO wealth_holding(user_id, product_id, amount, purchase_time, status) "
            + "VALUES(#{userId}, #{productId}, #{amount}, #{purchaseTime}, #{status})")
    @Options(useGeneratedKeys = true, keyProperty = "id")
    int insertHolding(WealthHolding holding);

    @Update("UPDATE wealth_holding SET status = 'REDEEMED' WHERE id = #{id} AND user_id = #{userId} AND status = 'HOLDING'")
    int redeemHolding(@Param("id") Long id, @Param("userId") Long userId);
}
