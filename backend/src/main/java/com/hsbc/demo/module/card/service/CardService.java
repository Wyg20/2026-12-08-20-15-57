package com.hsbc.demo.module.card.service;

import com.hsbc.demo.module.card.dto.BindCardRequest;
import com.hsbc.demo.module.card.vo.CardVO;
import com.hsbc.demo.module.transaction.vo.TransactionVO;
import java.util.List;

/** 银行卡服务：绑卡、冻结、挂失与账单。 */
public interface CardService {

    List<CardVO> listMyCards(Long userId);

    CardVO bindCard(Long userId, BindCardRequest request);

    void freeze(Long userId, Long cardId);

    void lost(Long userId, Long cardId);

    /** 信用卡申请（P1）。 */
    CardVO applyCreditCard(Long userId, BindCardRequest request);

    /** 信用卡账单（P1）。 */
    List<TransactionVO> bill(Long userId, Long cardId);
}
