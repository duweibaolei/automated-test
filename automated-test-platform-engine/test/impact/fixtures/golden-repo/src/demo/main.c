#include "user.h"

int main(void) {
    struct user value = {0};
    return user_save(&value);
}
