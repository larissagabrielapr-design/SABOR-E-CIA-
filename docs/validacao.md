# Roteiro de avaliação

| Requisitos | O que demonstrar |
| --- | --- |
| RF-001–003 | Filtrar o cardápio, abrir o prato e colocar duas versões do mesmo prato no carrinho com observações diferentes. Aumentar, diminuir e remover uma linha. |
| RF-004–008 | Entrar no checkout via carrinho, criar uma conta de cliente, confirmar com pagamento simulado e consultar acompanhamento e histórico. |
| RF-009–014 | Criar categoria e prato inativo. Tentar ativar sem ficha. Cadastrar rendimento, ingredientes, quantidade, fator de correção e modo de preparo. Salvar e verificar custo, porcentagem e cor. |
| RF-015–020 | Consultar pedidos com filtro e paginação, abrir os detalhes e conferir a confirmação automática ao concluir o checkout. Avançar as etapas da cozinha e da entrega. Cancelar outro pedido confirmado com motivo e conferir o histórico. |
| RF-021–026 | Cadastrar dois fornecedores com CNPJ válido, registrar ofertas em unidades compatíveis, cotar, criar compra, enviar e receber com lote e validade. Alterar o preço no catálogo e abrir o histórico. |
| RF-027–033 | Cadastrar ingrediente, lançar entrada e perda, conferir saldo, alertas e histórico. Validar saída por venda e estorno por cancelamento. |
| RF-034–037 | Selecionar período no painel e comparar KPIs, estoque mínimo, ranking e faturamento diário. |
| RF-038–043 | Criar contas de gerente e cozinheiro pela tela Equipe. Confirmar que cliente e cozinheiro são bloqueados na área de fornecedores. Desativar o cozinheiro e verificar que o JWT anterior é recusado. |

As regras RN01–RN10 são tratadas nos serviços e validações e apoiadas por restrições do banco. Para conferência dos requisitos não funcionais, veja o README, a configuração de segurança, as migrações, os DTOs e as listagens paginadas, além do Swagger. Os gráficos usam séries limitadas a 30 dias e ranking de cinco resultados.

O servidor recalcula a prévia do custo à medida que a ficha válida é editada. A aprovação de ponta a ponta em produção depende da publicação e da verificação pública.
