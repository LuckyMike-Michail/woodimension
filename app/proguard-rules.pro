# Project-specific R8 rules. Room, DataStore, Navigation and Compose ship their own consumer
# rules, and the app uses no reflection, so very little is needed here.

# Keep line numbers in crash reports readable (they're mapped back with the mapping.txt R8 writes
# to app/build/outputs/mapping/), while hiding the original source file names.
-keepattributes SourceFile,LineNumberTable
-renamesourcefileattribute SourceFile
