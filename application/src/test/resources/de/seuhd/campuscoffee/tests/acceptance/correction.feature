Feature: Correct a Coffee count
  A admin can correct a coffee count anytime and a note records the coffee change

  Scenario: A admin undoes a coffee outside the grace period
    Given the user "maxmustermann" has 3 coffees
    When the admin jane_doe corrects the coffee count to 2 with note "Double Tap on 16.11"
    Then the response status is 200
    And the coffee count is 2
    And corrections list "3,2,"Double Tap on 16.11",jane_doe"


  Scenario Outline:Undo a coffee outside the grace period gets rejected
    Given the user "maxmustermann" has 3 coffees
    When the <user> undoes the coffee with <note>
    Then the response status is <status>
    And the coffee count is <count_after>
    And the <corrections> of "maxmustermann" list <count_before>, <count_after, <note>, and <user>.

    Examples:
    | user          | status| count_before | count_after |note                 | corrections                          |
    | maxmustermann | 403   | 3            |      3      |"Double Tap on 16.11"|3,2"Double Tap on 16.11",maxmustermann|
    | jane_doe      | 400   | 3            |      3      |""                   |3,2,"",jane_doe                       |
    | jane_doe      | 400   | 3            |      3      |"Double Tap on 16.11 |3,-1,"Double Tap on 16.11",jane_doe   |

  Scenario Outline: Admin correction removes coffee, then user undo returns 409 Conflict
    Given the user "maxmustermann" has 2 coffees, the last one added at 09:00:00
    And the user adds a coffee at 10:00:00
    When the admin jane_doe corrects the coffee count to 2 with note "<note>"
    Then the response status is 200
    And the coffee count is 2

    Given the user "maxmustermann" coffee added at <coffee_time_added> was removed by the correction
    When the user undoes the coffee at <time>
    Then the response status is 409
    And the coffee count is 2

    Examples:
    coffee_time_before │ coffee_time_added │ note         │ time │
    │ 09:00:00         │ 10:00:00          │ "Double tap" │ 10:03:00  │
