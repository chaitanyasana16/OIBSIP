package com.library.web.member;

import com.library.domain.Fine;
import com.library.domain.Reservation;
import com.library.domain.User;
import com.library.service.FineService;
import com.library.service.LoanService;
import com.library.service.QueryService;
import com.library.service.ReservationService;
import com.library.service.UserService;
import com.library.web.dto.QueryForm;
import jakarta.validation.Valid;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Member-facing controller for loans, reservations, fines, and support queries.
 */
@Controller
public class MemberController {

    private final UserService userService;
    private final LoanService loanService;
    private final ReservationService reservationService;
    private final FineService fineService;
    private final QueryService queryService;

    public MemberController(
            UserService userService,
            LoanService loanService,
            ReservationService reservationService,
            FineService fineService,
            QueryService queryService
    ) {
        this.userService = userService;
        this.loanService = loanService;
        this.reservationService = reservationService;
        this.fineService = fineService;
        this.queryService = queryService;
    }

    @PostMapping("/loans/issue/{bookId}")
    public String issueBook(@PathVariable Long bookId, Authentication auth, RedirectAttributes redirect) {
        User member = userService.getByUsername(auth.getName());
        loanService.issueBook(bookId, member);
        redirect.addFlashAttribute("successMessage", "Book issued successfully! Check My Loans for your due date.");
        return "redirect:/loans/my";
    }

    @PostMapping("/loans/{loanId}/return")
    public String returnBook(@PathVariable Long loanId, Authentication auth, RedirectAttributes redirect) {
        User member = userService.getByUsername(auth.getName());
        Fine fine = loanService.returnBook(loanId, member);
        if (fine != null) {
            redirect.addFlashAttribute("successMessage",
                    "Book returned. An overdue fine of ₹" + fine.getAmount() + " has been recorded.");
        } else {
            redirect.addFlashAttribute("successMessage", "Book returned on time. Thank you!");
        }
        return "redirect:/loans/my";
    }

    @GetMapping("/loans/my")
    public String myLoans(Authentication auth, Model model) {
        User member = userService.getByUsername(auth.getName());
        model.addAttribute("loans", loanService.getMemberLoans(member.getId()));
        model.addAttribute("fineService", fineService);
        model.addAttribute("today", java.time.LocalDate.now());
        return "member/loans";
    }

    @PostMapping("/reservations/book/{bookId}")
    public String reserveBook(@PathVariable Long bookId, Authentication auth, RedirectAttributes redirect) {
        User member = userService.getByUsername(auth.getName());
        reservationService.reserveBook(bookId, member);
        redirect.addFlashAttribute("successMessage", "Reservation placed! Check My Reservations for your queue position.");
        return "redirect:/reservations/my";
    }

    @PostMapping("/reservations/{reservationId}/cancel")
    public String cancelReservation(@PathVariable Long reservationId, Authentication auth, RedirectAttributes redirect) {
        User member = userService.getByUsername(auth.getName());
        reservationService.cancelReservation(reservationId, member);
        redirect.addFlashAttribute("successMessage", "Reservation cancelled.");
        return "redirect:/reservations/my";
    }

    @GetMapping("/reservations/my")
    public String myReservations(Authentication auth, Model model) {
        User member = userService.getByUsername(auth.getName());
        List<Reservation> reservations = reservationService.getMemberReservations(member.getId());
        Map<Long, Integer> queuePositions = new HashMap<>();
        for (Reservation r : reservations) {
            queuePositions.put(r.getId(), reservationService.getQueuePosition(r));
        }
        model.addAttribute("reservations", reservations);
        model.addAttribute("queuePositions", queuePositions);
        return "member/reservations";
    }

    @GetMapping("/fines/my")
    public String myFines(Authentication auth, Model model) {
        User member = userService.getByUsername(auth.getName());
        model.addAttribute("fines", fineService.getMemberFines(member.getId()));
        model.addAttribute("unpaidTotal", fineService.getUnpaidTotalForMember(member.getId()));
        return "member/fines";
    }

    @GetMapping("/queries")
    public String myQueries(Authentication auth, Model model) {
        User member = userService.getByUsername(auth.getName());
        model.addAttribute("queryForm", new QueryForm());
        model.addAttribute("queries", queryService.getMemberQueries(member.getId()));
        return "member/queries";
    }

    @PostMapping("/queries")
    public String submitQuery(
            @Valid @ModelAttribute("queryForm") QueryForm form,
            BindingResult bindingResult,
            Authentication auth,
            Model model,
            RedirectAttributes redirect
    ) {
        User member = userService.getByUsername(auth.getName());
        if (bindingResult.hasErrors()) {
            model.addAttribute("queries", queryService.getMemberQueries(member.getId()));
            return "member/queries";
        }
        queryService.submitQuery(member, form.getSubject(), form.getMessage());
        redirect.addFlashAttribute("successMessage", "Your query has been submitted to the library.");
        return "redirect:/queries";
    }
}
