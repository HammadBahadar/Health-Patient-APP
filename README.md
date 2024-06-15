# Health Patient

My MCS final year project. It's an Android app for a small hospital or clinic where patients can find a doctor, book appointments and check their reports, and doctors can keep track of their patients.

Built in Android Studio using Java and XML, with SQLite to store the data on the phone.

## What it does

**Patients**
- Sign up and log in
- Search doctors by name, speciality or department, and see their schedule and fee
- Book an appointment and cancel it if plans change
- See their medical history, prescriptions and lab results

**Doctors**
- See which patients are booked on a particular day
- Write down the patient's history, current condition, medication and lab tests
- Check a patient's previous records and lab results before the visit

**Admin**
- Add doctors, departments and lab tests
- Post lab results
- Manage patients and other admins

Only patients can create their own account. Doctors and admins are added by an admin.

## Running it

1. Open the project in Android Studio.
2. Let Gradle sync, then hit Run on an emulator or a phone.
3. Log in with the default admin account:
   - Username: `admin`
   - Password: `Admin@123`

   The app asks you to change this password the first time you log in.
4. As the admin, add a department, a lab test and a doctor.
5. Log out, sign up as a patient and book an appointment.

## Tests

There are UI tests for the login, patient, doctor and admin flows in `app/src/androidTest`. Run them from Android Studio, or with:

```
./gradlew connectedAndroidTest
```
