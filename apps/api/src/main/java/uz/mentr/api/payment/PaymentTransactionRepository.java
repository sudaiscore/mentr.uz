package uz.mentr.api.payment;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.UUID;

@Repository
public interface PaymentTransactionRepository extends JpaRepository<PaymentTransaction, UUID> {

    List<PaymentTransaction> findAllByPayment_IdOrderByPaidAtDesc(UUID paymentId);

    boolean existsByPayment_Id(UUID paymentId);

    boolean existsByTransactionReference(String transactionReference);
}
