# kotlinx.serialization supplies consumer rules for generated serializers.
# Keep metadata used by serializer lookup and Navigation 3 saved state.
-keepattributes Signature,InnerClasses,EnclosingMethod,*Annotation*

# Room opens WorkManager's generated database by its derived class name.
-keep,allowoptimization class androidx.work.impl.WorkDatabase { *; }
-keep,allowoptimization class androidx.work.impl.WorkDatabase_Impl { <init>(); }

# DefaultSettingsRepository persists the enum names across app updates.
-keepclassmembers enum com.posely.data.settings.domain.model.GenderPreference {
    public static final ** *;
}
