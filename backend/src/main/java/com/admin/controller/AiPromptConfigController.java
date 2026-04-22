package com.admin.controller;

import com.admin.dto.Result;
import com.admin.entity.AiPromptConfig;
import com.admin.mapper.AiPromptConfigMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/ai/prompt-config")
@RequiredArgsConstructor
public class AiPromptConfigController {

    private final AiPromptConfigMapper promptConfigMapper;

    @GetMapping
    public Result<List<AiPromptConfig>> list() {
        return Result.success(promptConfigMapper.findAll());
    }

    @GetMapping("/{id}")
    public Result<AiPromptConfig> getById(@PathVariable Long id) {
        return Result.success(promptConfigMapper.findById(id));
    }

    @PostMapping
    public Result<Void> create(@RequestBody AiPromptConfig config) {
        promptConfigMapper.insert(config);
        return Result.success();
    }

    @PutMapping
    public Result<Void> update(@RequestBody AiPromptConfig config) {
        promptConfigMapper.update(config);
        return Result.success();
    }

    @DeleteMapping("/{id}")
    public Result<Void> delete(@PathVariable Long id) {
        promptConfigMapper.deleteById(id);
        return Result.success();
    }
}
