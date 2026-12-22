package vn.finora.transaction.repository;

import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import vn.finora.transaction.entity.Transaction;

public interface TransactionRepository extends JpaRepository<Transaction, Long> {

    Optional<Transaction> findByIdAndUserId(Long id, Long userId);

    @Query(nativeQuery = true, value = "SELECT * FROM transactions WHERE id = :id AND user_id = :userId")
    Optional<Transaction> findIncludingDeleted(Long id, Long userId);

    /** Gồm cả bản ghi đã xoá mềm: gửi lặp không được tạo lại giao dịch người dùng đã xoá. */
    @Query(nativeQuery = true, value = "SELECT * FROM transactions WHERE user_id = :userId AND client_request_id = :clientRequestId")
    Optional<Transaction> findByClientRequest(Long userId, UUID clientRequestId);

    /** Đọc thẳng từ database, không qua bản đã nạp trong bộ nhớ. */
    @Query(nativeQuery = true, value = "SELECT version FROM transactions WHERE id = :id AND user_id = :userId")
    Optional<Long> findCurrentVersion(Long id, Long userId);
}
