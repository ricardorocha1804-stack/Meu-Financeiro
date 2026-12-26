# Meu Financeiro — Android offline (MVP)

## Gerar o APK pela nuvem (sem Android Studio)
1. Crie uma conta no GitHub, se ainda não tiver.
2. Crie um repositório novo e envie todo o conteúdo desta pasta para ele.
3. No GitHub, abra a aba **Actions**.
4. Se aparecer a confirmação para permitir Actions, autorize.
5. Selecione **Gerar APK Android** e clique em **Run workflow**.
6. Quando terminar, abra a execução concluída e baixe o artefato **Meu-Financeiro-APK**.
7. Extraia o ZIP baixado. Dentro dele estará `app-debug.apk`.
8. Envie o APK ao celular e abra-o para instalar. Se o Android pedir, permita a instalação pelo aplicativo usado para abrir o arquivo.

## Gerar localmente
Abra esta pasta no Android Studio, aguarde o Gradle Sync e use **Build > Build Bundle(s) / APK(s) > Build APK(s)**.

## O que esta primeira versão contém
- Banco SQLite local no aparelho (offline).
- Lançamentos de receitas, despesas e investimentos.
- Categorias separadas por tipo.
- Resumo mensal, orçamento, gráficos por categoria e metas.
- Comparação entre orçamento e despesas realizadas.

## Limitações desta primeira versão
- Os dados ficam somente no aparelho; ainda não há sincronização online.
- Faça backup antes de desinstalar o app ou trocar de celular.
- Ainda não importa automaticamente a planilha e não tem controle de faturas parceladas, cartões ou dívidas.
- O APK de depuração gerado pelo fluxo é apropriado para teste pessoal. Para distribuição ampla, será necessário preparar assinatura de lançamento.
