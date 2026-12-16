# Controle Agratto (Android IR)

App Android em Kotlin para controlar ar-condicionado Agratto pelo emissor infravermelho (IR) do **Redmi Note 5 Pro** (e outros celulares com IR).

## Como gerar o APK e instalar

1. Abra a pasta `AgrattoRemote` no **Android Studio**.
2. Aguarde o Gradle sincronizar as dependências.
3. Conecte o **Redmi Note 5 Pro** via USB (com **Depuração USB** ativada) e clique em **Run** (`▶`), **ou** vá em `Build > Build Bundle(s) / APK(s) > Build APK(s)` e copie o `.apk` gerado para o celular.

## Como usar

1. Aponte a parte superior do celular (onde fica o LED IR) para o ar-condicionado.
2. Teste primeiro com o protocolo padrão **TCL / Agratto (Padrão)** no seletor do topo.
3. Se o ar não responder, troque no seletor para **Gree (Alternativo 1)** ou **Midea / Coolix (Alternativo 2)** e aperte o botão de ligar (`⏻`).
