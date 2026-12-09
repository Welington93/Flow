# Flow — versão nativa (Android)

App Android **nativo** em Kotlin + Jetpack Compose, sem WebView.
O APK híbrido (Capacitor, pasta `apk/`) continua existindo até o nativo
ficar pronto; os dois usam o mesmo `applicationId` (`com.welington.flow`)
e a mesma chave release, então o nativo instala por cima do híbrido.

Documentação completa da arquitetura, do que foi portado e do que falta:
[`docs/NATIVE.md`](../docs/NATIVE.md).
