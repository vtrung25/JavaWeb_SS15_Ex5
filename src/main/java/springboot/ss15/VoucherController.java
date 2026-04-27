package springboot.ss15;

import jakarta.persistence.OptimisticLockException;
import org.springframework.orm.ObjectOptimisticLockingFailureException;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

@Controller
@RequestMapping("/cart")
public class VoucherController {

    private final VoucherService voucherService;

    public VoucherController(VoucherService voucherService) {
        this.voucherService = voucherService;
    }

    @GetMapping
    public String viewCart(Model model) {
        return "cart";
    }

    @PostMapping("/apply-voucher")
    public String applyVoucher(@RequestParam("userId") Long userId,
                               @RequestParam("code") String code,
                               Model model) {
        try {
            voucherService.applyVoucher(userId, code);
            model.addAttribute("successMessage", "Áp dụng mã giảm giá thành công! Bạn được nhận ưu đãi từ mã: " + code);
        } catch (OptimisticLockException | ObjectOptimisticLockingFailureException e) {
            model.addAttribute("errorMessage", "Mã giảm giá đã hết lượt sử dụng do có nhiều người cùng áp dụng trong một thời điểm.");
        } catch (Exception e) {
            model.addAttribute("errorMessage", e.getMessage());
        }
        return "cart";
    }
}
