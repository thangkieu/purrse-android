# kotlinx.serialization keeps its generated serializers through its own rules. Keep the data model names too,
# so a backup file from one build reads in the next.
-keep class com.thangkieu.purrse.core.** { *; }
