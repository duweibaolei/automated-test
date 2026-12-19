#include "user.h"

const char* user_name(const struct user* value) {
    return value->name;
}

int user_save(struct user* value) {
    return value != 0;
}
