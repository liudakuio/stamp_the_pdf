package com.ruoyi.web;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

/**
 * 仿若依后台首页入口。
 */
@Controller
public class HomeController
{
    @GetMapping({ "/", "/index" })
    public String index()
    {
        return "index";
    }
}
