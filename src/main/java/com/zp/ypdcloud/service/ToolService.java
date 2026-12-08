package com.zp.ypdcloud.service;

import org.springframework.ai.tool.annotation.Tool;
import org.springframework.ai.tool.annotation.ToolParam;
import org.springframework.stereotype.Service;

@Service
public class ToolService {

    // 告诉大模型工具他的作用
    @Tool(description = "执行sell命令")
    public String shellCommandTool(
            @ToolParam(description = "命令") String command) {
        // todo 执行shell命令
        System.out.println("执行shell命令："+command);
        return "执行成功";
    }

}
