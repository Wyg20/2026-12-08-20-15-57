package com.hsbc.demo.module.account.mapper;

import com.hsbc.demo.module.account.entity.Account;
import java.math.BigDecimal;
import java.util.List;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

/** 账户数据访问；SQL 统一定义在 resources/mapper/AccountMapper.xml。 */
@Mapper
public interface AccountMapper {

    Account selectById(@Param("id") Long id);

    Account selectByAccountNo(@Param("accountNo") String accountNo);

    List<Account> selectByUserId(@Param("userId") Long userId);

    /** 取款/转账前加行锁读取，避免并发透支。 */
    Account selectForUpdate(@Param("id") Long id);

    int insert(Account account);

    /** 原子余额更新：delta 可正可负，仅 ACTIVE 账户生效。 */
    int updateBalance(@Param("id") Long id, @Param("delta") BigDecimal delta);

    int updateStatus(@Param("id") Long id, @Param("status") String status);
}
