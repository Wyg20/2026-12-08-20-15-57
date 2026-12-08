package com.hsbc.demo.module.account.service;

import com.hsbc.demo.module.account.dto.DepositRequest;
import com.hsbc.demo.module.account.dto.OpenAccountRequest;
import com.hsbc.demo.module.account.dto.TransferRequest;
import com.hsbc.demo.module.account.dto.WithdrawRequest;
import com.hsbc.demo.module.account.vo.AccountVO;
import java.util.List;

/** 账户开户、存取款与转账服务。 */
public interface AccountService {

    AccountVO openAccount(Long userId, OpenAccountRequest request);

    List<AccountVO> listMyAccounts(Long userId);

    AccountVO getAccount(Long userId, Long accountId);

    AccountVO deposit(Long userId, DepositRequest request);

    AccountVO withdraw(Long userId, WithdrawRequest request);

    void transfer(Long userId, TransferRequest request);

    /** 跨行转账模拟（P1），内部与同行转账共用账务逻辑。 */
    void transferCross(Long userId, TransferRequest request);
}
