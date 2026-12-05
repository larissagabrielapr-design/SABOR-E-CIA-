package br.com.saborecia.controller;

import br.com.saborecia.dto.DashboardDto.*;
import br.com.saborecia.service.DashboardService;
import br.com.saborecia.service.DashboardService.Periodo;
import java.util.List;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@io.swagger.v3.oas.annotations.security.SecurityRequirement(name="jwt")
@RestController
@RequestMapping("/api/admin/dashboard")
@PreAuthorize("hasAnyRole('ADMIN','GERENTE')")
public class DashboardController {
    private final DashboardService dashboard;
    public DashboardController(DashboardService dashboard) { this.dashboard = dashboard; }

    @GetMapping("/resumo")
    public Resumo resumo(@RequestParam(defaultValue="HOJE") Periodo periodo) { return dashboard.resumo(periodo); }

    @GetMapping("/top-pratos")
    public List<Ranking> ranking(@RequestParam(defaultValue="SEMANA") Periodo periodo) { return dashboard.ranking(periodo); }

    @GetMapping("/vendas")
    public List<Venda> vendas(@RequestParam(defaultValue="SEMANA") Periodo periodo) { return dashboard.vendas(periodo); }
}
