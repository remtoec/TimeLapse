# Archived signing notes for 2.2 through 2.6

These notes describe superseded builds. Use [TimeLapse Astro](../BUILDING.md) for current installs.

## Studio 2.6 installation compatibility

The [Studio ZIP](https://github.com/remtoec/TimeLapse/actions/runs/49503971623/artifacts/16859869661) and [Astro ZIP](https://github.com/remtoec/TimeLapse/actions/runs/49503971623/artifacts/16860074579) contain the same guide and editing features, version code 14. Both use the development certificate with SHA-256 digest `fa14f094f4ab236cb74c9c0b5a4f722e0c6f720d0f2c59e87380f895825fae38`. It differs from 2.5. Installing over the same 2.5 package fails signature verification.

* With Studio installed and Astro unused, open **app-astro.apk** after extraction. With Astro installed and Studio unused, open **app-studio.apk**.
* The original TimeLapse app has a separate package ID. Either new package can coexist with it. The new installation needs its own folder access and has separate saved projects.
* If both packages are installed, preserve them if you need their private projects. A compatible signing key is needed for an in-place upgrade. Removing either package deletes its private project. These development artifacts do not solve signing continuity.

## Studio 2.5 installation compatibility

[Studio 2.5](https://github.com/remtoec/TimeLapse/actions/runs/49501343742/artifacts/16860126885) and [Astro 2.5](https://github.com/remtoec/TimeLapse/actions/runs/49501343742/artifacts/16859549342) contain the same tripod detector, version code 13. Their signer certificate SHA-256 digest is `a8dd5c8e5d1e7b44361591693e34f119ef9b4dc4776728aeb573dd6e7f2ba81f`. The 2.4 Actions build used a different certificate. Android blocks a direct update between those builds.

If only Studio is installed, extract the Astro ZIP and open app-astro.apk. If only Astro or original TimeLapse is installed, use app-studio.apk. Each package needs its own JPEG folder grant. Keep installations containing projects you need. If both Studio and Astro are already occupied, an in-place upgrade needs a compatible signing key. Removing an app deletes its private project.

## Studio 2.4 installation compatibility

Both [Studio 2.4](https://github.com/remtoec/TimeLapse/actions/runs/49498136074/artifacts/16859466503) and [Astro 2.4](https://github.com/remtoec/TimeLapse/actions/runs/49498136074/artifacts/16859566560) include composition grouping. They use version code 12. The Actions signing certificate SHA-256 digest is `804fbd916b809913a68edd09b0ac1113c174035c6dadaddb744c33adbf01279d`. It differs from the Studio and Astro 2.3 build below. Those versions cannot be upgraded in place with this certificate.

Use the package that is not already installed. For example, with Studio 2.3 and no Astro installation, extract the Astro ZIP and open app-astro.apk. Each app needs its own folder grant. Keep earlier installations that contain projects you need. Uninstalling loses their internal data. If both are occupied, a compatible retained key is needed to update either installation in place.

## Studio 2.3 installation compatibility

Both ARM64 packages in [run 49494722892](https://github.com/remtoec/TimeLapse/actions/runs/49494722892) include Meteor Finder. The version code is 11. The signer certificate SHA-256 is `6d4478ad5149a29ab30071fe34521245383983fe1f3ec82c4491e25c92fccbf8`. The Studio 2.1 and 2.2 certificates below differ, so this build cannot update those packages in place.

* With only an original TimeLapse or Astro installation, extract and open [app-studio.apk](https://github.com/remtoec/TimeLapse/actions/runs/49494722892/artifacts/16857841972).
* With Studio already installed and the Astro package unused, extract and open [app-astro.apk](https://github.com/remtoec/TimeLapse/actions/runs/49494722892/artifacts/16857567449).
* If both packages contain important projects, keep both installed. Neither package can read the other's internal project data. A compatible retained signing key is required for a normal update. Do not remove an app to resolve a certificate mismatch without a recoverable backup.

## Studio 2.2 installation compatibility

The Studio 2.2 artifact built from e4b01396 uses package `com.dan.timelapse.studio`, version code 10. Original TimeLapse and Astro have other package names. They can remain installed. Grant Studio access to the JPEG folder separately. No automatic project migration takes place.

The verified 2.1 and 2.2 Actions builds have different signer certificate SHA-256 digests. Android will refuse to replace the 2.1 Studio build below with the 2.2 Studio APK. Keep the old install if it contains needed projects or reviews. Uninstalling deletes private data. **Save project** is internal storage and does not protect against uninstall. Future production upgrades require a retained private signing key for that package.

| Commit | Certificate SHA-256 from apksigner |
| --- | --- |
| 71be0582 | 7f8cfb83e0c46e0da9e7d5cd37bf3ba86aba6860a4313d774f7072f5eafb8d0a |
| e4b01396 | b01d68e0c41cf036162bf1f57b3cfb9771368613a79b9f455baf5695e9483768 |
