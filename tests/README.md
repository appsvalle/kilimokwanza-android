# Reader checks

`bash tests/build-instrumentation.sh` builds an unsigned CI app and test package. CI signs copies with a new disposable certificate, installs them only on an emulator and runs:

```sh
ANDROID_SERIAL=emulator-5554 bash ci/test-device.sh
```

This removes only earlier `org.kilimokwanza.ci` and `org.kilimokwanza.readerqa` installations on that disposable emulator. GNU `timeout` is required (provided on the Ubuntu runner).

The 12 checks exercise the existing source's private static reader helpers through reflection: HTML and entity decoding, Unicode, empty text, title extraction, missing fields, original article dates, malformed/absent dates, UTF-8 responses, error-response limits and empty responses. No activity is launched, so the tests do not fetch live articles or modify website records.

Reports contain fictional input only. This initial CI suite does not claim to exercise end-to-end scrolling, phone sharing, all network error paths or live website availability.
