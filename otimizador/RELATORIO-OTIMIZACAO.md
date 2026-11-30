# Relatório comparativo da otimização

Projetor com Android 12 (Rockchip RK3326, 4 núcleos, 1 GB de RAM, 3,7 GB de armazenamento).

## Como foi medido

- Mesmo script nas duas medições: `scripts/diagnostico.sh` (só leitura).
- Mesma condição: projetor parado na tela inicial, cerca de 10 minutos depois de ligar, sem apps abertos.
- **Antes:** 2026-11-20, 11 min ligado, logo depois do debloat inicial e da troca de launcher.
- **Depois:** 2026-11-20, 10 min ligado, com todas as otimizações aplicadas.

Medir também consome um pouco de memória: os comandos do diagnóstico e o `dumpsys` acordam os apps por alguns instantes. O efeito é o mesmo nas duas medições, então a comparação é justa. Sem medição rodando, a RAM do projetor otimizado ficou em **45%**.

## Resultado

| Indicador | Antes | Depois | Mudança |
|---|---|---|---|
| RAM em uso | 50% | 47% (45% sem medição) | −3 a −5 pontos |
| RAM disponível para apps | 480 MB | 513 MB | +33 MB |
| zRAM (memória comprimida) em uso | 102 MB | 32 MB | −69% |
| Pressão de memória (some/full, média de 5 min) | 0,40 / 0,22 | 0,14 / 0,03 | −65% / −86% |
| CPU ocupada em repouso (de 400%) | ~28% | ~12% | −57% |
| Temperatura do processador | 53,7 °C | 50,3 °C | −3,4 °C |
| Armazenamento livre | 1,7 GB | 2,7 GB | +1,0 GB |
| Apps avisados ao ligar (`BOOT_COMPLETED`) | 25 | 15 | −10 |
| Apps compilados em `speed` | 1 | 7 | +6 |
| Tempo de boot | 48 s | 48 s | igual |
| Internet (ping 1.1.1.1) | 24 ms, 0% perda | 24 ms, 0% perda | igual |

## O que foi feito

| Ajuste | Efeito |
|---|---|
| Desativar o agente do fabricante, que reativava apps a cada boot | Os apps desativados não voltam mais |
| Desativar apps do fabricante sem uso (itvbox, testes, assistente de voz, launcher original e outros) | Menos processos na memória e menos CPU parada |
| Desativar apps do sistema sem uso num projetor (alertas de emergência de celular, câmera, papel de parede, login de Wi‑Fi público, visualizador HTML, configuração do 1º boot) | Menos coisas no boot |
| Desligar o início automático de QuickShare, Media Center e Termux | Continuam abrindo quando o usuário quiser |
| Compilar em `speed` os 7 apps de uso diário (entre eles a launcher, o YouTube e o app de stream) e em `speed-profile` o Google Play Services e a Play Store | Apps abrem e respondem mais rápido |
| DNS privado com bloqueio de anúncios e rastreadores | Menos anúncios nos apps (os do YouTube não dá para bloquear por DNS) |
| Limpar caches de apps | +1 GB livre |
| Launcher próprio e leve, com botão "Otimizar" que fecha tudo o que não está na tela | Libera memória com um clique, sem fechar o sistema |

Todas as mudanças ficam registradas em log com o comando de desfazer. `scripts/restaurar.sh` desfaz tudo na ordem inversa.

## O que não mudou e por quê

- **Tempo de boot (48 s):** é dominado pelo próprio Android e pelo firmware, não pelos apps.
- **Google Play Services (~90 MB):** é um serviço permanente. Só sai desativando o Google, e aí se perde a Play Store, o YouTube oficial e o login.
- **Anúncios do YouTube:** vêm do mesmo servidor dos vídeos, então o DNS não consegue separar.

## Decisões mantidas

- Google Play Services ativo (Play Store e YouTube oficial funcionando).
- ADB pela rede ligado, porque o botão "Otimizar" e a troca de tela inicial dependem dele. Risco conhecido: qualquer aparelho na mesma rede consegue acesso root.
- Bluetooth sempre ligado e funcionando.
