package com.microgames.website.controllers;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import com.microgames.website.dto.NewsForm;
import com.microgames.website.entities.NewsCategory;
import com.microgames.website.entities.NewsGame;
import com.microgames.website.entities.WebDashboard;
import com.microgames.website.security.CustomUserDetails;
import com.microgames.website.security.StaffRoles;
import com.microgames.website.services.NewsAdminService;
import com.microgames.website.services.NewsService;

/**
 * Herramienta de administración: noticias de la portada. Solo personal (StaffRoles); SecurityConfig ya lo exige para
 * /admin/** y aquí se vuelve a comprobar.
 */
@Controller
@RequestMapping("/admin/news")
public class AdminNewsController {

    /** Valor del botón "Publicar ahora" (parámetro action). */
    private static final String ACTION_PUBLISH = "publish";

    private final NewsAdminService newsAdmin;

    public AdminNewsController(NewsAdminService newsAdmin) {
        this.newsAdmin = newsAdmin;
    }

    @GetMapping
    public String list(@AuthenticationPrincipal CustomUserDetails principal, Model model) {
        requireStaff(principal);
        model.addAttribute("rows", newsAdmin.rows());
        model.addAttribute("homeLimit", NewsService.HOME_LIMIT);
        return "admin-news";
    }

    @GetMapping("/new")
    public String create(@AuthenticationPrincipal CustomUserDetails principal, Model model) {
        requireStaff(principal);
        return form(model, null, newsAdmin.blankForm(principal.getDisplayName()), List.of());
    }

    @GetMapping("/{id}")
    public String edit(@AuthenticationPrincipal CustomUserDetails principal, @PathVariable Long id, Model model) {
        requireStaff(principal);
        NewsForm form = newsAdmin.formFor(id).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
        return form(model, id, form, List.of());
    }

    @PostMapping
    public String saveNew(@AuthenticationPrincipal CustomUserDetails principal,
                          @ModelAttribute("newsForm") NewsForm form,
                          @RequestParam(name = "action", required = false) String action,
                          Model model, RedirectAttributes flash) {
        return save(principal, null, form, action, model, flash);
    }

    @PostMapping("/{id}")
    public String saveExisting(@AuthenticationPrincipal CustomUserDetails principal, @PathVariable Long id,
                               @ModelAttribute("newsForm") NewsForm form,
                               @RequestParam(name = "action", required = false) String action,
                               Model model, RedirectAttributes flash) {
        return save(principal, id, form, action, model, flash);
    }

    @PostMapping("/{id}/delete")
    public String delete(@AuthenticationPrincipal CustomUserDetails principal, @PathVariable Long id,
                         RedirectAttributes flash) {
        requireStaff(principal);
        newsAdmin.delete(id);
        flash.addFlashAttribute("adminMessage", "Noticia borrada.");
        return "redirect:/admin/news";
    }

    /** Si hay errores se vuelve a mostrar el formulario con lo escrito (no se pierde el texto). */
    private String save(CustomUserDetails principal, Long id, NewsForm form, String action, Model model,
                        RedirectAttributes flash) {
        requireStaff(principal);
        NewsAdminService.SaveResult result = newsAdmin.save(id, form, ACTION_PUBLISH.equals(action));
        if (!result.errors().isEmpty()) {
            return form(model, id, form, result.errors());
        }
        flash.addFlashAttribute("adminMessage", "Noticia guardada.");
        return "redirect:/admin/news/" + result.id();
    }

    private String form(Model model, Long id, NewsForm form, List<String> errors) {
        model.addAttribute("newsId", id);
        model.addAttribute("newsForm", form);
        model.addAttribute("adminErrors", errors);
        model.addAttribute("categories", NewsCategory.values());
        model.addAttribute("games", NewsGame.values());
        model.addAttribute("maxTitle", WebDashboard.MAX_TITLE);
        model.addAttribute("maxAuthor", WebDashboard.MAX_AUTHOR);
        model.addAttribute("maxSummary", WebDashboard.MAX_SUMMARY);
        model.addAttribute("maxBody", WebDashboard.MAX_BODY);
        return "admin-news-form";
    }

    private static void requireStaff(CustomUserDetails principal) {
        if (!StaffRoles.isStaff(principal)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND);
        }
    }
}
