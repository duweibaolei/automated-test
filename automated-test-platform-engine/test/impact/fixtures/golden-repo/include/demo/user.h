#ifndef DEMO_USER_H
#define DEMO_USER_H

struct user {
    char name[32];
};

const char* user_name(const struct user* value);
int user_save(struct user* value);

#endif /* DEMO_USER_H */
