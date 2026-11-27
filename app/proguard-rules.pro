# kotlinx.serialization ships its own consumer rules. These keep the holiday file models
# readable after shrinking, because they are only reached through generated serializers.
-keep class com.tamilnaatkaatti.pro.engine.calendar.** { *; }
-keepattributes *Annotation*, InnerClasses
