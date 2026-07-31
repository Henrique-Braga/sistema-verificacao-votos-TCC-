/**
 * URL base da API do backend Spring Boot.
 *
 * O sistema roda localmente na máquina da secretaria: front-end (Angular,
 * `ng serve`, porta 4200) e back-end (Spring Boot, porta 8080) no mesmo
 * computador. Não há variação de ambiente (dev/staging/prod) porque o
 * sistema não é implantado em servidor remoto — por isso o valor é fixo
 * aqui em vez de em arquivos de `environment`.
 */
export const API_BASE = 'http://localhost:8080/api';
