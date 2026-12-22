package vn.finora.category.controller;

import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import vn.finora.category.dto.CategoryResponse;
import vn.finora.category.dto.SaveCategoryRequest;
import vn.finora.category.entity.CategoryType;
import vn.finora.category.service.CategoryService;
import vn.finora.common.security.AuthenticatedUserId;
import vn.finora.common.web.StatusFilter;

@RestController
@RequestMapping("/api/v1/categories")
public class CategoryController {

    private final CategoryService categories;

    CategoryController(CategoryService categories) {
        this.categories = categories;
    }

    @GetMapping
    List<CategoryResponse> list(@AuthenticatedUserId Long userId, @RequestParam(required = false) CategoryType type,
            @RequestParam(defaultValue = "ACTIVE") StatusFilter status) {
        return categories.list(userId, type, status);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    CategoryResponse create(@AuthenticatedUserId Long userId, @Valid @RequestBody SaveCategoryRequest body) {
        return categories.create(userId, body);
    }

    @GetMapping("/{id}")
    CategoryResponse get(@AuthenticatedUserId Long userId, @PathVariable Long id) {
        return categories.get(userId, id);
    }

    @PutMapping("/{id}")
    CategoryResponse update(@AuthenticatedUserId Long userId, @PathVariable Long id, @Valid @RequestBody SaveCategoryRequest body) {
        return categories.update(userId, id, body);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void delete(@AuthenticatedUserId Long userId, @PathVariable Long id) {
        categories.delete(userId, id);
    }

    @PostMapping("/{id}/archive")
    CategoryResponse archive(@AuthenticatedUserId Long userId, @PathVariable Long id) {
        return categories.archive(userId, id);
    }

    @PostMapping("/{id}/unarchive")
    CategoryResponse unarchive(@AuthenticatedUserId Long userId, @PathVariable Long id) {
        return categories.unarchive(userId, id);
    }
}
