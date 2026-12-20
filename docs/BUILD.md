# Build e ambiente

## Requisitos
- Android Studio compatível com Android Gradle Plugin 9.4.
- JDK 17.
- Android SDK Platform 37.
- Gradle 9.6.0 (fixado no wrapper).
- Conexão à internet no primeiro build para baixar ferramentas e dependências.

## Comandos
Na raiz do projeto:

```bash
gradle --version
gradle :app:assembleDebug
gradle :app:testDebugUnitTest
```

O APK de debug, quando o build for concluído, será gerado em `app/build/outputs/apk/debug/app-debug.apk`.

## Compatibilidade
- `minSdk = 29`: Android 10.
- `targetSdk = 36`: comportamento de destino Android 16 nesta fundação.
- `compileSdk = 37`: APIs de compilação mais recentes necessárias à linha atual do Compose.

A versão do Gradle foi alinhada ao requisito mínimo do AGP 9.4. O CI instala JDK e Android SDK e executa a montagem do APK. O primeiro resultado do CI será usado para corrigir eventuais incompatibilidades reais, em vez de presumir que a configuração está validada apenas por inspeção. 
