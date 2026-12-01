# Giữ nguyên các POJO model và Retrofit interface khi bật minify ở bản Release
-keep class com.ptuddd.cowallet.core.model.** { *; }
-keep interface com.ptuddd.cowallet.**.*Api { *; }
