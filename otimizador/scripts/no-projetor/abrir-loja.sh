#!/system/bin/sh
# Abre a Play Store do projetor na página de um app.
# Uso: abrir-loja.sh <pacote>   (padrão: Projectivy Launcher)
pacote="${1:-com.spocky.projengmenu}"
am start -a android.intent.action.VIEW -d "market://details?id=$pacote"
