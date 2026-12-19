# Project-specific R8 rules go here.

# Tink (used by androidx.security:security-crypto) references compile-only
# Error Prone annotations that aren't shipped in the app.
-dontwarn com.google.errorprone.annotations.**
