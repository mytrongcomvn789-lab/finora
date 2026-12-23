package vn.finora.transaction.service;

import java.util.Collection;
import java.util.List;
import java.util.Map;
import vn.finora.transaction.dto.TransactionResponse.GoalLink;

/** Giao dịch là lần góp, rút của mục tiêu nào. Module tiết kiệm cài đặt, để giao dịch không phụ thuộc ngược lại. */
public interface TransactionGoalLinks {

    /** Theo id giao dịch; giao dịch không liên quan tới mục tiêu nào thì không có trong kết quả. */
    Map<Long, List<GoalLink>> findLinks(Long userId, Collection<Long> transactionIds);
}
