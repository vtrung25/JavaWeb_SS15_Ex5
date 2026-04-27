package springboot.ss15;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import java.time.LocalDateTime;

@Entity
@Getter
@Setter
@Table(name = "vouchers")
public class Voucher {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(unique = true)
    private String code;

    private Integer quantity;

    @Enumerated(EnumType.STRING)
    private VoucherStatus status;

    private LocalDateTime expirationDate;

    // Concurrency Control using Optimistic Locking
    @Version
    private Long version;

    public enum VoucherStatus {
        ACTIVE, INACTIVE
    }
}
