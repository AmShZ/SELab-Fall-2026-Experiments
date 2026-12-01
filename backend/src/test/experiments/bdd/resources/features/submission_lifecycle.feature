Feature: Submission lifecycle and input rules

  Background:
    Given a published course with an enrolled student and a published assignment

  Scenario: Resubmission replaces an ungraded answer
    Given the student has an existing answer "نسخه اول"
    When the student submits content "نسخه دوم" and URL ""
    Then the answer is accepted with content "نسخه دوم" and URL ""
    And the same submission is updated without a duplicate

  Scenario: A graded answer and its assessment cannot be replaced
    Given the student has an existing answer "نسخه اول"
    And that answer has grade 17 and feedback "خوب"
    When the student submits content "نسخه دوم" and URL ""
    Then submission is rejected with status 409 and message "پاسخ نمره‌دار قابل ویرایش نیست"
    And the existing answer and assessment are unchanged

  Scenario: Enrollment is required to submit
    Given the submitting student is not enrolled in the course
    When the student submits content "پاسخ" and URL ""
    Then submission is rejected with status 403 and message "ابتدا در این درس ثبت‌نام کنید"
    And no answer is stored for the student

  Scenario: Draft assignments do not accept answers
    Given the assignment is a draft
    When the student submits content "پاسخ" and URL ""
    Then submission is rejected with status 400 and message "تکلیف منتشر نشده است"
    And no answer is stored for the student

  Scenario: The submission deadline has passed
    Given the assignment deadline passed yesterday
    When the student submits content "پاسخ" and URL ""
    Then submission is rejected with status 400 and message "مهلت ارسال این تکلیف گذشته است"
    And no answer is stored for the student

  Scenario Outline: An answer contains exactly one supported content type
    When the student submits content "<content>" and URL "<url>"
    Then the content result is "<outcome>" with message "<message>"

    Examples:
      | content | url                        | outcome  | message                                             |
      | پاسخ    |                            | accepted |                                                     |
      |         | http://example.com/answer  | accepted |                                                     |
      |         | https://example.com/answer | accepted |                                                     |
      | پاسخ    | https://example.com/answer | rejected | پاسخ باید متنی یا یک نشانی اینترنتی باشد             |
      |         |                            | rejected | پاسخ باید متنی یا یک نشانی اینترنتی باشد             |
      |         | ftp://example.com/answer   | rejected | نشانی اینترنتی باید با http یا https شروع شود        |

  Scenario Outline: Grading enforces the scale and exposes the exact Persian letter
    Given the student has an existing answer "پاسخ برای تصحیح"
    When the instructor attempts grade <grade> with feedback "بازخورد"
    Then the grading result is "<outcome>" with letter "<letter>" and message "<message>"

    Examples:
      | grade | outcome  | letter | message                    |
      | -1    | rejected |        | نمره باید بین ۰ تا ۲۰ باشد  |
      | 0     | accepted | و      |                            |
      | 9     | accepted | و      |                            |
      | 10    | accepted | ه      |                            |
      | 11    | accepted | ه      |                            |
      | 12    | accepted | د      |                            |
      | 13    | accepted | د      |                            |
      | 14    | accepted | ج      |                            |
      | 15    | accepted | ج      |                            |
      | 16    | accepted | ب      |                            |
      | 17    | accepted | ب      |                            |
      | 18    | accepted | الف    |                            |
      | 20    | accepted | الف    |                            |
      | 21    | rejected |        | نمره باید بین ۰ تا ۲۰ باشد  |
