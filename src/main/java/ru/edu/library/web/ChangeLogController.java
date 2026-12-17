package ru.edu.library.web;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import ru.edu.library.data.ChangeLogRepository;

@Controller
@RequestMapping("/changes")
public class ChangeLogController {
    private final ChangeLogRepository repository;
    public ChangeLogController(ChangeLogRepository repository) { this.repository = repository; }

    @GetMapping
    public String list(Model model) {
        model.addAttribute("entries", repository.findAllByOrderByIdDesc());
        return "changes/list";
    }
}
