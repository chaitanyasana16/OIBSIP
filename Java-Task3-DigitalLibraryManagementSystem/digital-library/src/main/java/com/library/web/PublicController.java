package com.library.web;

import com.library.domain.Book;
import com.library.domain.User;
import com.library.exception.BusinessRuleException;
import com.library.service.BookService;
import com.library.service.LoanService;
import com.library.service.ReservationService;
import com.library.service.UserService;
import com.library.web.dto.RegisterForm;
import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

/**
 * Handles public catalogue browsing, login, registration, and access-denied pages.
 */
@Controller
public class PublicController {

    private final BookService bookService;
    private final UserService userService;
    private final LoanService loanService;
    private final ReservationService reservationService;

    public PublicController(
            BookService bookService,
            UserService userService,
            LoanService loanService,
            ReservationService reservationService
    ) {
        this.bookService = bookService;
        this.userService = userService;
        this.loanService = loanService;
        this.reservationService = reservationService;
    }

    @GetMapping("/")
    public String home() {
        return "redirect:/books";
    }

    @GetMapping("/login")
    public String loginPage(@RequestParam(required = false) String error, Model model) {
        if (error != null && !error.isBlank()) {
            model.addAttribute("loginError", error);
        }
        return "auth/login";
    }

    @GetMapping("/register")
    public String registerPage(Model model) {
        model.addAttribute("registerForm", new RegisterForm());
        return "auth/register";
    }

    @PostMapping("/register")
    public String registerSubmit(
            @Valid @ModelAttribute("registerForm") RegisterForm form,
            BindingResult bindingResult,
            Model model,
            RedirectAttributes redirect
    ) {
        if (bindingResult.hasErrors()) {
            return "auth/register";
        }
        try {
            userService.registerMember(
                    form.getName(), form.getEmail(), form.getUsername(),
                    form.getPassword(), form.getConfirmPassword()
            );
            redirect.addFlashAttribute("successMessage", "Registration successful! Please sign in.");
            return "redirect:/login";
        } catch (BusinessRuleException ex) {
            model.addAttribute("errorMessage", ex.getMessage());
            return "auth/register";
        }
    }

    @GetMapping("/books")
    public String catalogue(
            @RequestParam(required = false) Long categoryId,
            @RequestParam(required = false) String keyword,
            @RequestParam(defaultValue = "0") int page,
            Model model
    ) {
        Page<Book> booksPage = bookService.browse(categoryId, keyword, page);
        model.addAttribute("booksPage", booksPage);
        model.addAttribute("categories", bookService.getAllCategories());
        model.addAttribute("selectedCategoryId", categoryId);
        model.addAttribute("keyword", keyword == null ? "" : keyword);
        return "books/list";
    }

    @GetMapping("/books/{id}")
    public String bookDetail(@PathVariable Long id, Authentication authentication, Model model) {
        Book book = bookService.getById(id);
        model.addAttribute("book", book);

        boolean isMember = authentication != null && authentication.getAuthorities().stream()
                .anyMatch(a -> "ROLE_USER".equals(a.getAuthority()));
        if (authentication != null && isMember) {
            User member = userService.getByUsername(authentication.getName());
            model.addAttribute("hasActiveLoan", loanService.hasActiveLoanForBook(member.getId(), id));
            model.addAttribute("hasActiveReservation", reservationService.hasActiveReservation(member.getId(), id));
            model.addAttribute("hasReadyHold", reservationService.findReadyHoldForMember(id, member.getId()).isPresent());
        }
        return "books/detail";
    }

    @GetMapping("/error/403")
    public String forbidden(Model model) {
        model.addAttribute("status", 403);
        model.addAttribute("errorTitle", "Access Denied");
        model.addAttribute("errorMessage", "You do not have permission to access this page.");
        return "error/error";
    }
}
