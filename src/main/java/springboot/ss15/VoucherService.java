package springboot.ss15;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.time.LocalDateTime;

@Service
public class VoucherService {

    private final VoucherRepository voucherRepository;
    private final UserRepository userRepository;
    private final UserVoucherRepository userVoucherRepository;

    public VoucherService(VoucherRepository voucherRepository, UserRepository userRepository, UserVoucherRepository userVoucherRepository) {
        this.voucherRepository = voucherRepository;
        this.userRepository = userRepository;
        this.userVoucherRepository = userVoucherRepository;
    }

    @Transactional
    public void applyVoucher(Long userId, String code) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new RuntimeException("Không tìm thấy User"));

        Voucher voucher = voucherRepository.findByCode(code)
                .orElseThrow(() -> new RuntimeException("Mã giảm giá không tồn tại"));

        if (voucher.getStatus() == Voucher.VoucherStatus.INACTIVE) {
            throw new RuntimeException("Mã giảm giá đã bị vô hiệu hóa");
        }

        if (voucher.getExpirationDate() != null && voucher.getExpirationDate().isBefore(LocalDateTime.now())) {
            throw new RuntimeException("Mã giảm giá đã quá hạn");
        }

        if (voucher.getQuantity() <= 0) {
            throw new RuntimeException("Mã giảm giá đã hết lượt sử dụng");
        }

        if (userVoucherRepository.findByUserAndVoucher(user, voucher).isPresent()) {
            throw new RuntimeException("Bạn đã sử dụng mã giảm giá này rồi");
        }

        // Reduce quantity
        voucher.setQuantity(voucher.getQuantity() - 1);
        voucherRepository.save(voucher);

        // Record usage
        UserVoucher userVoucher = new UserVoucher();
        userVoucher.setUser(user);
        userVoucher.setVoucher(voucher);
        userVoucher.setUsedAt(LocalDateTime.now());
        userVoucherRepository.save(userVoucher);
    }
}
