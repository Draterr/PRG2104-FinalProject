// Poon Chun Lok, 24134157
package foodrescue.model

import foodrescue.model.AppError.FieldError

// ai-assisted: #7
// why: bad input matters most here, so the smallest allowed quantity and the one below it are both checked
/** Checks which food details are accepted. */
class FoodSuite extends munit.FunSuite:

  test("valid details make a food"):
    val food = Food.create("Bread rolls", 50, Category.Bakery)
    assertEquals(food.map(_.name), Right("Bread rolls"))
    assertEquals(food.map(_.quantity), Right(50))
    assertEquals(food.map(_.category), Right(Category.Bakery))

  test("spaces around the name are removed"):
    assertEquals(Food.create("  Soup ", 5, Category.CookedMeal).map(_.name), Right("Soup"))

  test("a blank name is refused"):
    assertEquals(Food.create("   ", 5, Category.Produce), Left(FieldError("Food name", "can't be empty")))

  test("a quantity of 1 is the smallest allowed"):
    assertEquals(Food.create("Cake", 1, Category.Bakery).map(_.quantity), Right(1))

  test("a quantity of 0 is refused"):
    assertEquals(Food.create("Cake", 0, Category.Bakery), Left(FieldError("Quantity", "must be at least 1")))

  test("a negative quantity is refused"):
    assertEquals(Food.create("Cake", -3, Category.Bakery), Left(FieldError("Quantity", "must be at least 1")))

  test("the constructor can't be used to skip the checks"):
    assert(compileErrors("""new Food("", 0, Category.Bakery)""").nonEmpty)
    assert(compileErrors("""Food("", 0, Category.Bakery)""").nonEmpty)
