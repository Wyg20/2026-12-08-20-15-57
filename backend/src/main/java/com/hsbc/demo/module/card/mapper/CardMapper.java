package com.hsbc.demo.module.card.mapper;

import com.hsbc.demo.module.card.entity.BankCard;
import java.util.List;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Options;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

/** 银行卡数据访问。 */
@Mapper
public interface CardMapper {

    @Select("SELECT * FROM bank_card WHERE id = #{id}")
    BankCard selectById(@Param("id") Long id);

    @Select("SELECT * FROM bank_card WHERE card_no = #{cardNo}")
    BankCard selectByCardNo(@Param("cardNo") String cardNo);

    @Select("SELECT * FROM bank_card WHERE user_id = #{userId} ORDER BY id")
    List<BankCard> selectByUserId(@Param("userId") Long userId);

    @Select("SELECT * FROM bank_card WHERE account_id = #{accountId} ORDER BY id")
    List<BankCard> selectByAccountId(@Param("accountId") Long accountId);

    @Insert("INSERT INTO bank_card(card_no, account_id, user_id, card_type, status) "
            + "VALUES(#{cardNo}, #{accountId}, #{userId}, #{cardType}, #{status})")
    @Options(useGeneratedKeys = true, keyProperty = "id")
    int insert(BankCard card);

    @Update("UPDATE bank_card SET status = #{status} WHERE id = #{id}")
    int updateStatus(@Param("id") Long id, @Param("status") String status);
}
