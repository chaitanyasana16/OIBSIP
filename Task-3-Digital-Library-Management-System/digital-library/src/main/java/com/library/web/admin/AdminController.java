package com.library.web.admin;

import com.library.domain.Book;
import com.library.domain.LibraryQuery;
import com.library.domain.User;
import com.library.exception.BusinessRuleException;
import com.library.service.BookService;
import com.library.service.DashboardService;
import com.library.service.FineService;
import com.library.service.LoanService;
import com.library.service.QueryService;
import com.library.service.UserService;
import com.library.web.dto.BookForm;
import com.library.web.dto.ResolveQueryForm;
import jakarta.validation.Valid;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.time.Clock;
import java.time.LocalDate;

/**
 * Admin-only controller covering dashboard KPIs, books CRUD, active loans, members, fines, and queries.
 */
@Controller
@RequestMapping("/admin")
public class AdminController {

    private final DashboardService dashboardService;
    private final BookService bookService;
    private final LoanService loanService;
    private final UserService userService;
    private final FineService fineService;
    private final QueryService queryService;
    private final Clock clock;

    public AdminController(
            DashboardService dashboardService,
            BookService bookService,
            LoanService loanService,
            UserService userService,
            FineService fineService,
            QueryService queryService,
            Clock clock
    ) {
        this.dashboardService = dashboardService;
        this.bookService = bookService;
        this.loanService = loanService;
        this.userService = userService;
        this.fineService = fineService;
        this.queryService = queryService;
        this.clock = clock;
    }

    @GetMapping("/dashboard")
    public String dashboard(Model model) {
        model.addAttribute("stats", dashboardService.getStats());
        return "admin/dashboard";
    }

    // --- Books CRUD ---
    @GetMapping("/books")
    public String listBooks(
            @RequestParam(required = false) Long categoryId,
            @RequestParam(required = false) String keyword,
            @RequestParam(defaultValue = "0") int page,
            Model model
    ) {
        model.addAttribute("booksPage", bookService.browse(categoryId, keyword, page));
        model.addAttribute("categories", bookService.getAllCategories());
        model.addAttribute("selectedCategoryId", categoryId);
        model.addAttribute("keyword", keyword == null ? "" : keyword);
        return "admin/books";
    }

    @GetMapping("/books/new")
    public String newBookForm(Model model) {
        model.addAttribute("bookForm", new BookForm());
        model.addAttribute("categories", bookService.getAllCategories());
        model.addAttribute("isEdit", false);
        return "admin/book-form";
    }

    @PostMapping("/books/new")
    public String createBook(
            @Valid @ModelAttribute("bookForm") BookForm form,
            BindingResult bindingResult,
            Model model,
            RedirectAttributes redirect
    ) {
        if (bindingResult.hasErrors()) {
            model.addAttribute("categories", bookService.getAllCategories());
            model.addAttribute("isEdit", false);
            return "admin/book-form";
        }
        try {
            bookService.addBook(
                    form.getTitle(), form.getAuthor(), form.getIsbn(),
                    form.getCategoryId(), form.getNewCategoryName(), form.getTotalQuantity()
            );
            redirect.addFlashAttribute("successMessage", "Book added successfully.");
            return "redirect:/admin/books";
        } catch (BusinessRuleException ex) {
            model.addAttribute("errorMessage", ex.getMessage());
            model.addAttribute("categories", bookService.getAllCategories());
            model.addAttribute("isEdit", false);
            return "admin/book-form";
        }
    }

    @GetMapping("/books/{id}/edit")
    public String editBookForm(@PathVariable Long id, Model model) {
        Book book = bookService.getById(id);
        BookForm form = new BookForm();
        form.setTitle(book.getTitle());
        form.setAuthor(book.getAuthor());
        form.setIsbn(book.getIsbn());
        form.setCategoryId(book.getCategory().getId());
        form.setTotalQuantity(book.getTotalQuantity());

        model.addAttribute("bookId", id);
        model.addAttribute("bookForm", form);
        model.addAttribute("categories", bookService.getAllCategories());
        model.addAttribute("isEdit", true);
        return "admin/book-form";
    }

    @PostMapping("/books/{id}/edit")
    public String updateBook(
            @PathVariable Long id,
            @Valid @ModelAttribute("bookForm") BookForm form,
            BindingResult bindingResult,
            Model model,
            RedirectAttributes redirect
    ) {
        if (bindingResult.hasErrors()) {
            model.addAttribute("bookId", id);
            model.addAttribute("categories", bookService.getAllCategories());
            model.addAttribute("isEdit", true);
            return "admin/book-form";
        }
        try {
            bookService.updateBook(
                    id, form.getTitle(), form.getAuthor(), form.getIsbn(),
                    form.getCategoryId(), form.getNewCategoryName(), form.getTotalQuantity()
            );
            redirect.addFlashAttribute("successMessage", "Book updated successfully.");
            return "redirect:/admin/books";
        } catch (BusinessRuleException ex) {
            model.addAttribute("bookId", id);
            model.addAttribute("errorMessage", ex.getMessage());
            model.addAttribute("categories", bookService.getAllCategories());
            model.addAttribute("isEdit", true);
            return "admin/book-form";
        }
    }

    @PostMapping("/books/{id}/delete")
    public String deleteBook(@PathVariable Long id, RedirectAttributes redirect) {
        bookService.deleteBook(id);
        redirect.addFlashAttribute("successMessage", "Book deleted.");
        return "redirect:/admin/books";
    }

    // --- Issued / Overdue Loans ---
    @GetMapping("/loans")
    public String activeLoans(@RequestParam(defaultValue = "all") String filter, Model model) {
        boolean overdueOnly = "overdue".equalsIgnoreCase(filter);
        model.addAttribute("loans", loanService.listActiveLoans(overdueOnly));
        model.addAttribute("filter", overdueOnly ? "overdue" : "all");
        model.addAttribute("today", LocalDate.now(clock));
        model.addAttribute("fineService", fineService);
        return "admin/loans";
    }

    // --- Members ---
    @GetMapping("/members")
    public String listMembers(@RequestParam(required = false) String keyword, Model model) {
        model.addAttribute("members", userService.searchMembers(keyword));
        model.addAttribute("keyword", keyword == null ? "" : keyword);
        return "admin/members";
    }

    @GetMapping("/members/{id}")
    public String memberDetail(@PathVariable Long id, Model model) {
        User member = userService.getById(id);
        model.addAttribute("member", member);
        model.addAttribute("loans", loanService.getMemberLoans(id));
        model.addAttribute("fines", fineService.getMemberFines(id));
        model.addAttribute("unpaidTotal", fineService.getUnpaidTotalForMember(id));
        return "admin/member-detail";
    }

    @PostMapping("/members/{id}/toggle")
    public String toggleMember(@PathVariable Long id, Authentication auth, RedirectAttributes redirect) {
        userService.toggleEnabled(id, auth.getName());
        redirect.addFlashAttribute("successMessage", "Member account status updated.");
        return "redirect:/admin/members";
    }

    @PostMapping("/members/{id}/delete")
    public String deleteMember(@PathVariable Long id, Authentication auth, RedirectAttributes redirect) {
        userService.deleteMember(id, auth.getName());
        redirect.addFlashAttribute("successMessage", "Member account deleted.");
        return "redirect:/admin/members";
    }

    // --- Fines ---
    @GetMapping("/fines")
    public String listFines(@RequestParam(defaultValue = "all") String status, Model model) {
        model.addAttribute("fines", fineService.listFines(status));
        model.addAttribute("statusFilter", status.toLowerCase());
        return "admin/fines";
    }

    @PostMapping("/fines/{id}/pay")
    public String markFinePaid(@PathVariable Long id, Authentication auth, RedirectAttributes redirect) {
        User admin = userService.getByUsername(auth.getName());
        fineService.markAsPaid(id, admin);
        redirect.addFlashAttribute("successMessage", "Fine marked as paid.");
        return "redirect:/admin/fines";
    }

    // --- Queries ---
    @GetMapping("/queries")
    public String listQueries(Model model) {
        model.addAttribute("queries", queryService.getAllQueriesNewestFirst());
        return "admin/queries";
    }

    @GetMapping("/queries/{id}")
    public String viewQuery(@PathVariable Long id, Model model) {
        LibraryQuery query = queryService.getById(id);
        ResolveQueryForm form = new ResolveQueryForm();
        form.setAdminNote(query.getAdminNote());
        model.addAttribute("queryItem", query);
        model.addAttribute("resolveForm", form);
        return "admin/query-detail";
    }

    @PostMapping("/queries/{id}/resolve")
    public String resolveQuery(
            @PathVariable Long id,
            @Valid @ModelAttribute("resolveForm") ResolveQueryForm form,
            BindingResult bindingResult,
            Model model,
            RedirectAttributes redirect
    ) {
        if (bindingResult.hasErrors()) {
            model.addAttribute("queryItem", queryService.getById(id));
            return "admin/query-detail";
        }
        queryService.resolveQuery(id, form.getAdminNote());
        redirect.addFlashAttribute("successMessage", "Query marked as resolved.");
        return "redirect:/admin/queries";
    }
}
