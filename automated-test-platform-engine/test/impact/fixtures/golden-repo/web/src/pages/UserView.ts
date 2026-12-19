import {fetchUser, User} from '../api/user';

export class UserView {
    load(id: string): User {
        return fetchUser(id);
    }
}
